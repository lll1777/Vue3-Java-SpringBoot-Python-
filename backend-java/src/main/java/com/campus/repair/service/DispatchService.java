package com.campus.repair.service;

import com.campus.repair.entity.*;
import com.campus.repair.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Service
public class DispatchService {
    
    private static final Logger logger = LoggerFactory.getLogger(DispatchService.class);
    
    @Autowired
    private RepairOrderRepository repairOrderRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private WorkTypeRepository workTypeRepository;
    
    @Autowired
    private FaultCategoryRepository faultCategoryRepository;
    
    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
    private OrderStateMachineService stateMachineService;
    
    @Autowired
    private StatusHistoryRepository statusHistoryRepository;
    
    private final Map<String, AtomicBoolean> processingOrderLocks = new ConcurrentHashMap<>();
    
    private static final List<RepairOrder.OrderStatus> ACTIVE_STATUSES = Arrays.asList(
        RepairOrder.OrderStatus.PENDING,
        RepairOrder.OrderStatus.ASSIGNED,
        RepairOrder.OrderStatus.IN_PROGRESS
    );
    
    private static final String GENERAL_WORK_TYPE_CODE = "GENERAL";
    
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public RepairOrder assignOrder(Long orderId) {
        return assignOrderInternal(orderId, null, false);
    }
    
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public RepairOrder assignOrder(Long orderId, Long preferredTechnicianId) {
        return assignOrderInternal(orderId, preferredTechnicianId, false);
    }
    
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public RepairOrder forceAssignOrder(Long orderId, Long preferredTechnicianId) {
        return assignOrderInternal(orderId, preferredTechnicianId, true);
    }
    
    private RepairOrder assignOrderInternal(Long orderId, Long preferredTechnicianId, boolean force) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
            .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        if (order.getStatus() != RepairOrder.OrderStatus.PENDING) {
            if (order.getStatus() == RepairOrder.OrderStatus.ASSIGNED && order.getAssignedTo() != null) {
                logger.warn("报修单 {} 已被派单给 {}", orderId, order.getAssignedTo().getUsername());
                return order;
            }
            throw new IllegalStateException(
                String.format("报修单状态为 %s，无法派单", order.getStatus().getDescription())
            );
        }
        
        if (order.getAssignedTo() != null) {
            logger.info("报修单 {} 已被派单给 {}，直接返回", orderId, order.getAssignedTo().getUsername());
            return order;
        }
        
        String orderNumber = order.getOrderNumber();
        AtomicBoolean lock = processingOrderLocks.computeIfAbsent(orderNumber, k -> new AtomicBoolean(false));
        
        if (!lock.compareAndSet(false, true)) {
            logger.warn("报修单 {} 正在其他线程处理中", orderNumber);
            throw new IllegalStateException("该报修单正在派单处理中，请稍后再试");
        }
        
        try {
            return doAssignOrder(order, preferredTechnicianId, force);
        } finally {
            lock.set(false);
            processingOrderLocks.remove(orderNumber);
        }
    }
    
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.SERIALIZABLE)
    protected RepairOrder doAssignOrder(RepairOrder order, Long preferredTechnicianId, boolean force) {
        logger.info("开始派单，订单号: {}, 强制模式: {}", order.getOrderNumber(), force);
        
        RepairOrder freshOrder = repairOrderRepository.findByIdWithLock(order.getId())
            .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + order.getId()));
        
        if (freshOrder.getStatus() != RepairOrder.OrderStatus.PENDING) {
            logger.warn("订单状态已改变，当前状态: {}", freshOrder.getStatus());
            return freshOrder;
        }
        
        if (freshOrder.getAssignedTo() != null) {
            logger.info("订单已被其他线程派单给: {}", freshOrder.getAssignedTo().getUsername());
            return freshOrder;
        }
        
        if (freshOrder.getAsset() != null && !force) {
            validateAssetNotInMaintenance(freshOrder.getAsset(), freshOrder.getId());
        }
        
        User technician;
        if (preferredTechnicianId != null) {
            technician = userRepository.findById(preferredTechnicianId)
                .orElseThrow(() -> new IllegalArgumentException("指定的维修人员不存在"));
            validateTechnicianQualified(technician, freshOrder, force);
        } else {
            technician = findBestMatchingTechnician(freshOrder);
            if (technician == null) {
                if (!force) {
                    throw new IllegalStateException("找不到合适的维修人员，请手动派单");
                }
                technician = findAnyAvailableTechnician();
                if (technician == null) {
                    throw new IllegalStateException("没有任何可用的维修人员");
                }
                logger.warn("使用备用维修人员: {}", technician.getUsername());
            }
        }
        
        freshOrder.setAssignedTo(technician);
        
        try {
            freshOrder = stateMachineService.transition(
                freshOrder, 
                RepairOrder.OrderStatus.ASSIGNED, 
                technician, 
                "自动派单给 " + technician.getRealName()
            );
        } catch (Exception e) {
            logger.error("状态转换失败", e);
            throw new IllegalStateException("派单时状态转换失败: " + e.getMessage());
        }
        
        if (freshOrder.getAsset() != null) {
            Asset asset = freshOrder.getAsset();
            asset.setStatus(Asset.AssetStatus.IN_MAINTENANCE);
            assetRepository.save(asset);
            logger.info("资产 {} 状态已更新为维修中", asset.getAssetCode());
        }
        
        RepairOrder savedOrder = repairOrderRepository.save(freshOrder);
        
        logger.info("派单成功！订单号: {} -> 维修人员: {}", 
            savedOrder.getOrderNumber(), technician.getUsername());
        
        return savedOrder;
    }
    
    private void validateAssetNotInMaintenance(Asset asset, Long currentOrderId) {
        List<RepairOrder> activeOrders = repairOrderRepository.findActiveOrdersByAssetId(
            asset.getId(), ACTIVE_STATUSES);
        
        for (RepairOrder activeOrder : activeOrders) {
            if (!activeOrder.getId().equals(currentOrderId)) {
                throw new IllegalStateException(
                    String.format("资产 %s(%s) 已有正在处理的报修单：%s", 
                        asset.getName(), asset.getAssetCode(), activeOrder.getOrderNumber())
                );
            }
        }
    }
    
    private void validateTechnicianQualified(User technician, RepairOrder order, boolean force) {
        if (!technician.getRoles().stream().anyMatch(r -> 
            r.getName().equals("ROLE_TECHNICIAN") || r.getName().equals("ROLE_MAINTENANCE"))) {
            throw new IllegalArgumentException("该用户不是维修人员");
        }
        
        if (technician.getWorkTypes().isEmpty()) {
            if (force) {
                logger.warn("维修人员 {} 未分配任何工种，但强制派单模式下允许", technician.getUsername());
                return;
            }
            throw new IllegalArgumentException("该维修人员未分配任何工种");
        }
        
        Set<WorkType> requiredWorkTypes = getRequiredWorkTypes(order);
        if (requiredWorkTypes.isEmpty()) {
            return;
        }
        
        boolean hasRequiredSkill = technician.getWorkTypes().stream()
            .anyMatch(requiredWorkTypes::contains);
        
        if (!hasRequiredSkill) {
            if (force) {
                logger.warn("维修人员 {} 不具备所需工种，但强制派单模式下允许", technician.getUsername());
                return;
            }
            
            String requiredSkills = requiredWorkTypes.stream()
                .map(WorkType::getName)
                .collect(Collectors.joining("、"));
            throw new IllegalArgumentException("该维修人员不具备所需工种：" + requiredSkills);
        }
    }
    
    private Set<WorkType> getRequiredWorkTypes(RepairOrder order) {
        Set<WorkType> workTypes = new HashSet<>();
        
        if (order.getAsset() != null && order.getAsset().getWorkType() != null) {
            workTypes.add(order.getAsset().getWorkType());
            logger.debug("从资产获取工种: {}", order.getAsset().getWorkType().getName());
        }
        
        String faultCategoryName = order.getFaultCategory();
        if (faultCategoryName != null && !faultCategoryName.isEmpty()) {
            Optional<FaultCategory> fcByCode = faultCategoryRepository.findByCode(faultCategoryName);
            if (fcByCode.isPresent()) {
                workTypes.addAll(fcByCode.get().getWorkTypes());
                logger.debug("从故障分类代码获取工种: {} 个", fcByCode.get().getWorkTypes().size());
            } else {
                Optional<FaultCategory> fcByName = faultCategoryRepository.findByName(faultCategoryName);
                if (fcByName.isPresent()) {
                    workTypes.addAll(fcByName.get().getWorkTypes());
                    logger.debug("从故障分类名称获取工种: {} 个", fcByName.get().getWorkTypes().size());
                } else {
                    logger.warn("找不到故障分类: {}", faultCategoryName);
                }
            }
        }
        
        return workTypes;
    }
    
    private User findBestMatchingTechnician(RepairOrder order) {
        Set<WorkType> requiredWorkTypes = getRequiredWorkTypes(order);
        Set<String> requiredCodes = requiredWorkTypes.stream()
            .map(WorkType::getCode)
            .collect(Collectors.toSet());
        
        logger.info("派单匹配 - 订单: {}, 所需工种代码: {}", order.getOrderNumber(), requiredCodes);
        
        List<User> qualifiedTechnicians;
        
        if (requiredCodes.isEmpty()) {
            qualifiedTechnicians = userRepository.findByRoleNameWithWorkTypes("ROLE_TECHNICIAN").stream()
                .filter(u -> u.getWorkTypes() != null && !u.getWorkTypes().isEmpty())
                .collect(Collectors.toList());
            
            if (qualifiedTechnicians.isEmpty()) {
                qualifiedTechnicians = userRepository.findByRoleNameWithWorkTypes("ROLE_MAINTENANCE").stream()
                    .filter(u -> u.getWorkTypes() != null && !u.getWorkTypes().isEmpty())
                    .collect(Collectors.toList());
            }
        } else {
            qualifiedTechnicians = userRepository.findByWorkTypeCodes(requiredCodes).stream()
                .distinct()
                .filter(u -> u.getEnabled() != null && u.getEnabled())
                .collect(Collectors.toList());
            
            if (qualifiedTechnicians.isEmpty()) {
                logger.warn("找不到精确匹配工种的维修人员，尝试查找综合维修人员");
                
                Set<String> fallbackCodes = new HashSet<>(requiredCodes);
                fallbackCodes.add(GENERAL_WORK_TYPE_CODE);
                
                qualifiedTechnicians = userRepository.findByWorkTypeCodes(fallbackCodes).stream()
                    .distinct()
                    .filter(u -> u.getEnabled() != null && u.getEnabled())
                    .collect(Collectors.toList());
            }
            
            if (qualifiedTechnicians.isEmpty()) {
                logger.warn("仍找不到匹配的维修人员，尝试查找所有维修人员");
                qualifiedTechnicians = userRepository.findByRoleNameWithWorkTypes("ROLE_TECHNICIAN").stream()
                    .filter(u -> u.getWorkTypes() != null && !u.getWorkTypes().isEmpty())
                    .filter(u -> u.getEnabled() != null && u.getEnabled())
                    .collect(Collectors.toList());
            }
        }
        
        if (qualifiedTechnicians.isEmpty()) {
            logger.warn("找不到任何匹配的维修人员，订单: {}", order.getOrderNumber());
            return null;
        }
        
        logger.info("找到 {} 个候选维修人员", qualifiedTechnicians.size());
        
        return selectTechnicianByLoadAndMatch(qualifiedTechnicians, requiredCodes);
    }
    
    private User selectTechnicianByLoadAndMatch(List<User> technicians, Set<String> requiredCodes) {
        List<UserScore> scores = new ArrayList<>();
        
        for (User technician : technicians) {
            long load = repairOrderRepository.countByAssignedToAndStatusIn(technician, ACTIVE_STATUSES);
            
            int matchScore = 0;
            if (!requiredCodes.isEmpty()) {
                Set<String> techCodes = technician.getWorkTypes().stream()
                    .map(WorkType::getCode)
                    .collect(Collectors.toSet());
                
                for (String code : requiredCodes) {
                    if (techCodes.contains(code)) {
                        matchScore += 100;
                    }
                }
                
                if (techCodes.contains(GENERAL_WORK_TYPE_CODE)) {
                    matchScore += 10;
                }
            }
            
            scores.add(new UserScore(technician, load, matchScore));
        }
        
        scores.sort((a, b) -> {
            if (a.matchScore != b.matchScore) {
                return Integer.compare(b.matchScore, a.matchScore);
            }
            return Long.compare(a.load, b.load);
        });
        
        UserScore best = scores.get(0);
        logger.info("选择维修人员 {}，负载: {}, 匹配分数: {}", 
            best.user.getUsername(), best.load, best.matchScore);
        
        return best.user;
    }
    
    private User findAnyAvailableTechnician() {
        List<User> technicians = userRepository.findByRoleNameWithWorkTypes("ROLE_TECHNICIAN").stream()
            .filter(u -> u.getWorkTypes() != null && !u.getWorkTypes().isEmpty())
            .filter(u -> u.getEnabled() != null && u.getEnabled())
            .collect(Collectors.toList());
        
        if (technicians.isEmpty()) {
            technicians = userRepository.findByRoleNameWithWorkTypes("ROLE_MAINTENANCE").stream()
                .filter(u -> u.getWorkTypes() != null && !u.getWorkTypes().isEmpty())
                .filter(u -> u.getEnabled() != null && u.getEnabled())
                .collect(Collectors.toList());
        }
        
        if (technicians.isEmpty()) {
            return null;
        }
        
        return selectTechnicianByLoad(technicians);
    }
    
    private User selectTechnicianByLoad(List<User> technicians) {
        User bestTechnician = null;
        long minLoad = Long.MAX_VALUE;
        
        for (User technician : technicians) {
            long load = repairOrderRepository.countByAssignedToAndStatusIn(technician, ACTIVE_STATUSES);
            
            if (load < minLoad) {
                minLoad = load;
                bestTechnician = technician;
            }
        }
        
        return bestTechnician;
    }
    
    @Transactional(propagation = Propagation.REQUIRED)
    public RepairOrder reassignOrder(Long orderId, Long newTechnicianId, String reason) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
            .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        if (!stateMachineService.isActiveStatus(order.getStatus())) {
            throw new IllegalStateException("只有活跃状态的报修单可以转派");
        }
        
        User newTechnician = userRepository.findById(newTechnicianId)
            .orElseThrow(() -> new IllegalArgumentException("指定的维修人员不存在"));
        
        validateTechnicianQualified(newTechnician, order, false);
        
        User previousTechnician = order.getAssignedTo();
        
        if (previousTechnician != null && previousTechnician.getId().equals(newTechnicianId)) {
            logger.info("转派目标与当前维修人员相同，无需操作");
            return order;
        }
        
        TransferHistory transferHistory = new TransferHistory();
        transferHistory.setRepairOrder(order);
        transferHistory.setFromTechnician(previousTechnician);
        transferHistory.setToTechnician(newTechnician);
        transferHistory.setOperator(null);
        transferHistory.setReason(reason);
        transferHistory.setCreatedAt(LocalDateTime.now());
        
        order.setPreviousTechnician(previousTechnician);
        order.setAssignedTo(newTechnician);
        order.getTransferHistories().add(transferHistory);
        
        StatusHistory statusHistory = new StatusHistory();
        statusHistory.setRepairOrder(order);
        statusHistory.setFromStatus(order.getStatus());
        statusHistory.setToStatus(order.getStatus());
        statusHistory.setOperator(null);
        statusHistory.setRemark(
            String.format("转派: %s -> %s, 原因: %s",
                previousTechnician != null ? previousTechnician.getRealName() : "无",
                newTechnician.getRealName(),
                reason)
        );
        statusHistory.setCreatedAt(LocalDateTime.now());
        statusHistoryRepository.save(statusHistory);
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        logger.info("报修单 {} 从 {} 转派给 {}", savedOrder.getOrderNumber(),
            previousTechnician != null ? previousTechnician.getUsername() : "无",
            newTechnician.getUsername());
        
        return savedOrder;
    }
    
    @Transactional(propagation = Propagation.REQUIRED)
    public void processPendingOrdersBatch() {
        List<RepairOrder> pendingOrders = repairOrderRepository.findByStatus(RepairOrder.OrderStatus.PENDING);
        
        logger.info("开始批量处理待派单订单，数量: {}", pendingOrders.size());
        
        int successCount = 0;
        int failCount = 0;
        
        for (RepairOrder order : pendingOrders) {
            if (order.getAssignedTo() == null) {
                try {
                    assignOrder(order.getId());
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    logger.error("自动派单失败，订单: {}, 错误: {}", order.getOrderNumber(), e.getMessage());
                }
            }
        }
        
        logger.info("批量派单完成，成功: {}, 失败: {}", successCount, failCount);
    }
    
    public boolean isOrderProcessing(String orderNumber) {
        AtomicBoolean lock = processingOrderLocks.get(orderNumber);
        return lock != null && lock.get();
    }
    
    public Map<String, Object> getDispatchMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        
        long pendingCount = repairOrderRepository.countByStatus(RepairOrder.OrderStatus.PENDING);
        metrics.put("pendingOrders", pendingCount);
        
        long assignedCount = repairOrderRepository.countByStatus(RepairOrder.OrderStatus.ASSIGNED);
        metrics.put("assignedOrders", assignedCount);
        
        long inProgressCount = repairOrderRepository.countByStatus(RepairOrder.OrderStatus.IN_PROGRESS);
        metrics.put("inProgressOrders", inProgressCount);
        
        metrics.put("processingOrders", 
            processingOrderLocks.entrySet().stream()
                .filter(e -> e.getValue().get())
                .count());
        
        return metrics;
    }
    
    private static class UserScore {
        final User user;
        final long load;
        final int matchScore;
        
        UserScore(User user, long load, int matchScore) {
            this.user = user;
            this.load = load;
            this.matchScore = matchScore;
        }
    }
}
