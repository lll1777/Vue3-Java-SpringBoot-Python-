package com.campus.repair.service;

import com.campus.repair.entity.*;
import com.campus.repair.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.OptimisticLockException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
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
    
    private final Map<String, Long> processingOrderLocks = new ConcurrentHashMap<>();
    
    private static final List<RepairOrder.OrderStatus> ACTIVE_STATUSES = Arrays.asList(
        RepairOrder.OrderStatus.PENDING,
        RepairOrder.OrderStatus.ASSIGNED,
        RepairOrder.OrderStatus.IN_PROGRESS
    );
    
    @Transactional
    public RepairOrder assignOrder(Long orderId) {
        return assignOrder(orderId, null);
    }
    
    @Transactional
    public RepairOrder assignOrder(Long orderId, Long preferredTechnicianId) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
            .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        if (order.getStatus() != RepairOrder.OrderStatus.PENDING) {
            throw new IllegalStateException("只有待派单状态的报修单可以派单");
        }
        
        if (order.getAssignedTo() != null) {
            logger.info("报修单 {} 已被派单给 {}", orderId, order.getAssignedTo().getUsername());
            return order;
        }
        
        Long existingLock = processingOrderLocks.get(order.getOrderNumber());
        if (existingLock != null && !existingLock.equals(Thread.currentThread().getId())) {
            throw new IllegalStateException("该报修单正在派单处理中，请稍后再试");
        }
        
        processingOrderLocks.put(order.getOrderNumber(), Thread.currentThread().getId());
        
        try {
            if (order.getAsset() != null) {
                validateAssetNotInMaintenance(order.getAsset(), order.getId());
            }
            
            User technician;
            if (preferredTechnicianId != null) {
                technician = userRepository.findById(preferredTechnicianId)
                    .orElseThrow(() -> new IllegalArgumentException("指定的维修人员不存在"));
                validateTechnicianQualified(technician, order);
            } else {
                technician = findBestMatchingTechnician(order);
                if (technician == null) {
                    throw new IllegalStateException("找不到合适的维修人员，请手动派单");
                }
            }
            
            order.setAssignedTo(technician);
            order = stateMachineService.transition(order, RepairOrder.OrderStatus.ASSIGNED, technician, 
                "自动派单给 " + technician.getRealName());
            
            if (order.getAsset() != null) {
                order.getAsset().setStatus(Asset.AssetStatus.IN_MAINTENANCE);
                assetRepository.save(order.getAsset());
            }
            
            order = repairOrderRepository.save(order);
            
            logger.info("报修单 {} 成功派单给维修人员 {}", order.getOrderNumber(), technician.getUsername());
            
            return order;
            
        } catch (OptimisticLockException e) {
            logger.warn("派单时发生乐观锁冲突，订单ID: {}", orderId);
            throw new IllegalStateException("派单冲突，请稍后重试");
        } finally {
            processingOrderLocks.remove(order.getOrderNumber());
        }
    }
    
    private void validateAssetNotInMaintenance(Asset asset, Long currentOrderId) {
        List<RepairOrder> activeOrders = repairOrderRepository.findActiveOrdersByAssetId(asset.getId(), ACTIVE_STATUSES);
        
        for (RepairOrder activeOrder : activeOrders) {
            if (!activeOrder.getId().equals(currentOrderId)) {
                throw new IllegalStateException(
                    String.format("资产 %s(%s) 已有正在处理的报修单：%s", 
                        asset.getName(), asset.getAssetCode(), activeOrder.getOrderNumber())
                );
            }
        }
    }
    
    private void validateTechnicianQualified(User technician, RepairOrder order) {
        if (!technician.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_TECHNICIAN"))) {
            throw new IllegalArgumentException("该用户不是维修人员");
        }
        
        if (technician.getWorkTypes().isEmpty()) {
            throw new IllegalArgumentException("该维修人员未分配任何工种");
        }
        
        Set<WorkType> requiredWorkTypes = getRequiredWorkTypes(order);
        if (!requiredWorkTypes.isEmpty()) {
            boolean hasRequiredSkill = technician.getWorkTypes().stream()
                .anyMatch(requiredWorkTypes::contains);
            
            if (!hasRequiredSkill) {
                String requiredSkills = requiredWorkTypes.stream()
                    .map(WorkType::getName)
                    .collect(Collectors.joining("、"));
                throw new IllegalArgumentException("该维修人员不具备所需工种：" + requiredSkills);
            }
        }
    }
    
    private Set<WorkType> getRequiredWorkTypes(RepairOrder order) {
        Set<WorkType> workTypes = new HashSet<>();
        
        if (order.getAsset() != null && order.getAsset().getWorkType() != null) {
            workTypes.add(order.getAsset().getWorkType());
        }
        
        faultCategoryRepository.findByCode(order.getFaultCategory()).ifPresent(fc -> {
            workTypes.addAll(fc.getWorkTypes());
        });
        
        return workTypes;
    }
    
    private User findBestMatchingTechnician(RepairOrder order) {
        Set<WorkType> requiredWorkTypes = getRequiredWorkTypes(order);
        Set<String> requiredCodes = requiredWorkTypes.stream()
            .map(WorkType::getCode)
            .collect(Collectors.toSet());
        
        List<User> qualifiedTechnicians;
        
        if (requiredCodes.isEmpty()) {
            qualifiedTechnicians = userRepository.findByRoleNameWithWorkTypes("ROLE_TECHNICIAN").stream()
                .filter(u -> u.getWorkTypes() != null && !u.getWorkTypes().isEmpty())
                .collect(Collectors.toList());
        } else {
            qualifiedTechnicians = userRepository.findByWorkTypeCodes(requiredCodes).stream()
                .distinct()
                .collect(Collectors.toList());
        }
        
        if (qualifiedTechnicians.isEmpty()) {
            logger.warn("找不到匹配工种的维修人员，订单: {}", order.getOrderNumber());
            return null;
        }
        
        return selectTechnicianByLoad(qualifiedTechnicians);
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
    
    @Transactional
    public RepairOrder reassignOrder(Long orderId, Long newTechnicianId, String reason) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
            .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        if (!stateMachineService.isActiveStatus(order.getStatus())) {
            throw new IllegalStateException("只有活跃状态的报修单可以转派");
        }
        
        User newTechnician = userRepository.findById(newTechnicianId)
            .orElseThrow(() -> new IllegalArgumentException("指定的维修人员不存在"));
        
        validateTechnicianQualified(newTechnician, order);
        
        User previousTechnician = order.getAssignedTo();
        order.setPreviousTechnician(previousTechnician);
        order.setAssignedTo(newTechnician);
        
        TransferHistory transferHistory = new TransferHistory();
        transferHistory.setRepairOrder(order);
        transferHistory.setFromTechnician(previousTechnician);
        transferHistory.setToTechnician(newTechnician);
        transferHistory.setReason(reason);
        transferHistory.setCreatedAt(LocalDateTime.now());
        
        order.getTransferHistories().add(transferHistory);
        
        order = repairOrderRepository.save(order);
        
        logger.info("报修单 {} 从 {} 转派给 {}", order.getOrderNumber(), 
            previousTechnician != null ? previousTechnician.getUsername() : "无",
            newTechnician.getUsername());
        
        return order;
    }
    
    @Transactional
    public void processPendingOrdersBatch() {
        List<RepairOrder> pendingOrders = repairOrderRepository.findPendingOrdersForAssignmentWithLock();
        
        for (RepairOrder order : pendingOrders) {
            if (order.getAssignedTo() == null) {
                try {
                    assignOrder(order.getId());
                } catch (Exception e) {
                    logger.error("自动派单失败，订单: {}, 错误: {}", order.getOrderNumber(), e.getMessage());
                }
            }
        }
    }
    
    public boolean isOrderProcessing(String orderNumber) {
        return processingOrderLocks.containsKey(orderNumber);
    }
    
    public Map<String, Object> getDispatchMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        
        long pendingCount = repairOrderRepository.countByStatus(RepairOrder.OrderStatus.PENDING);
        metrics.put("pendingOrders", pendingCount);
        
        metrics.put("processingOrders", processingOrderLocks.size());
        
        return metrics;
    }
}
