package com.campus.repair.service;

import com.campus.repair.dto.RepairOrderDTO;
import com.campus.repair.entity.*;
import com.campus.repair.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class RepairOrderService {
    
    @Autowired
    private RepairOrderRepository repairOrderRepository;
    
    @Autowired
    private StatusHistoryRepository statusHistoryRepository;
    
    @Autowired
    private TransferHistoryRepository transferHistoryRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
    private FaultCategoryRepository faultCategoryRepository;
    
    @Autowired
    private UserService userService;
    
    private final Random random = new Random();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    
    public String generateOrderNumber() {
        String timestamp = LocalDateTime.now().format(formatter);
        String randomStr = String.format("%04d", random.nextInt(10000));
        return "BX" + timestamp + randomStr;
    }
    
    @Transactional
    public RepairOrder createRepairOrder(RepairOrderDTO dto) {
        RepairOrder order = new RepairOrder();
        order.setOrderNumber(generateOrderNumber());
        order.setTitle(dto.getTitle());
        order.setDescription(dto.getDescription());
        order.setFaultCategory(dto.getFaultCategory());
        order.setLocation(dto.getLocation());
        order.setContactInfo(dto.getContactInfo());
        order.setImageUrls(dto.getImageUrls());
        order.setStatus(RepairOrder.OrderStatus.PENDING);
        
        if (dto.getPriority() != null) {
            order.setPriority(RepairOrder.PriorityLevel.valueOf(dto.getPriority()));
        }
        
        User submitter = userService.getCurrentUser();
        order.setSubmitter(submitter);
        
        if (dto.getAssetId() != null) {
            Asset asset = assetRepository.findById(dto.getAssetId())
                    .orElseThrow(() -> new RuntimeException("资产不存在"));
            order.setAsset(asset);
        }
        
        updateFaultCategoryUsage(dto.getFaultCategory());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, null, RepairOrder.OrderStatus.PENDING, submitter, "报修单创建");
        
        return savedOrder;
    }
    
    private void updateFaultCategoryUsage(String categoryName) {
        faultCategoryRepository.findByName(categoryName).ifPresent(category -> {
            category.setUsageCount(category.getUsageCount() + 1);
            faultCategoryRepository.save(category);
        });
    }
    
    @Transactional
    public RepairOrder autoAssignOrder(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.PENDING) {
            throw new RuntimeException("只有待接单状态的报修单才能派单");
        }
        
        User assignedTechnician = findSuitableTechnician(order);
        
        if (assignedTechnician == null) {
            throw new RuntimeException("没有可用的维修人员");
        }
        
        order.setAssignedTo(assignedTechnician);
        order.setStatus(RepairOrder.OrderStatus.ASSIGNED);
        order.setAssignedAt(LocalDateTime.now());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, RepairOrder.OrderStatus.PENDING, 
                RepairOrder.OrderStatus.ASSIGNED, userService.getCurrentUser(), 
                "系统自动派单给: " + assignedTechnician.getRealName());
        
        return savedOrder;
    }
    
    private User findSuitableTechnician(RepairOrder order) {
        List<User> technicians = userService.getMaintenanceWorkers();
        
        if (technicians.isEmpty()) {
            return null;
        }
        
        User bestTechnician = null;
        int minPendingOrders = Integer.MAX_VALUE;
        
        for (User technician : technicians) {
            List<RepairOrder> pendingOrders = repairOrderRepository.findByAssignedTo(technician).stream()
                    .filter(o -> o.getStatus() == RepairOrder.OrderStatus.ASSIGNED || 
                                 o.getStatus() == RepairOrder.OrderStatus.IN_PROGRESS)
                    .collect(Collectors.toList());
            
            if (pendingOrders.size() < minPendingOrders) {
                minPendingOrders = pendingOrders.size();
                bestTechnician = technician;
            }
        }
        
        return bestTechnician;
    }
    
    @Transactional
    public RepairOrder manualAssignOrder(Long orderId, Long technicianId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.PENDING && 
            order.getStatus() != RepairOrder.OrderStatus.ASSIGNED) {
            throw new RuntimeException("当前状态不支持派单");
        }
        
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new RuntimeException("维修人员不存在"));
        
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        
        if (order.getAssignedTo() != null && !order.getAssignedTo().getId().equals(technicianId)) {
            addTransferHistory(order, order.getAssignedTo(), technician, "手动转派");
        }
        
        order.setAssignedTo(technician);
        order.setStatus(RepairOrder.OrderStatus.ASSIGNED);
        order.setAssignedAt(LocalDateTime.now());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, oldStatus, 
                RepairOrder.OrderStatus.ASSIGNED, userService.getCurrentUser(), 
                "手动派单给: " + technician.getRealName());
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder startRepair(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.ASSIGNED) {
            throw new RuntimeException("只有已派单状态的报修单才能开始维修");
        }
        
        User currentUser = userService.getCurrentUser();
        if (!order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有被指派的维修人员才能开始维修");
        }
        
        order.setStatus(RepairOrder.OrderStatus.IN_PROGRESS);
        order.setStartedAt(LocalDateTime.now());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, RepairOrder.OrderStatus.ASSIGNED, 
                RepairOrder.OrderStatus.IN_PROGRESS, currentUser, "开始维修");
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder completeRepair(Long orderId, String solution, String materialsUsed, Double laborHours) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.IN_PROGRESS) {
            throw new RuntimeException("只有维修中状态的报修单才能完成维修");
        }
        
        User currentUser = userService.getCurrentUser();
        if (!order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有被指派的维修人员才能完成维修");
        }
        
        order.setStatus(RepairOrder.OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        order.setSolution(solution);
        order.setMaterialsUsed(materialsUsed);
        order.setLaborHours(laborHours);
        
        if (order.getAsset() != null) {
            Asset asset = order.getAsset();
            asset.setStatus(Asset.AssetStatus.NORMAL);
            asset.setLastMaintenanceDate(LocalDateTime.now());
            assetRepository.save(asset);
        }
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, RepairOrder.OrderStatus.IN_PROGRESS, 
                RepairOrder.OrderStatus.COMPLETED, currentUser, "完成维修");
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder transferOrder(Long orderId, Long targetTechnicianId, String reason) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.ASSIGNED && 
            order.getStatus() != RepairOrder.OrderStatus.IN_PROGRESS) {
            throw new RuntimeException("当前状态不支持转派");
        }
        
        User currentUser = userService.getCurrentUser();
        if (order.getAssignedTo() == null || !order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有被指派的维修人员才能转派工单");
        }
        
        User targetTechnician = userRepository.findById(targetTechnicianId)
                .orElseThrow(() -> new RuntimeException("目标维修人员不存在"));
        
        if (targetTechnician.getId().equals(currentUser.getId())) {
            throw new RuntimeException("不能转派给自己");
        }
        
        addTransferHistory(order, order.getAssignedTo(), targetTechnician, reason);
        
        order.setPreviousTechnician(order.getAssignedTo());
        order.setAssignedTo(targetTechnician);
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, order.getStatus(), order.getStatus(), 
                currentUser, "转派给: " + targetTechnician.getRealName() + "，原因: " + reason);
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder urgeOrder(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() == RepairOrder.OrderStatus.COMPLETED || 
            order.getStatus() == RepairOrder.OrderStatus.EVALUATED ||
            order.getStatus() == RepairOrder.OrderStatus.CLOSED) {
            throw new RuntimeException("已完成的报修单不能催单");
        }
        
        User currentUser = userService.getCurrentUser();
        if (!order.getSubmitter().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有提交人才能催单");
        }
        
        order.setUrgencyCount(order.getUrgencyCount() + 1);
        order.setLastUrgencyAt(LocalDateTime.now());
        
        if (order.getUrgencyCount() >= 3) {
            order.setPriority(RepairOrder.PriorityLevel.URGENT);
        } else if (order.getUrgencyCount() >= 2) {
            order.setPriority(RepairOrder.PriorityLevel.HIGH);
        }
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, order.getStatus(), order.getStatus(), 
                currentUser, "催单，当前催单次数: " + order.getUrgencyCount());
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder cancelOrder(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() == RepairOrder.OrderStatus.IN_PROGRESS || 
            order.getStatus() == RepairOrder.OrderStatus.COMPLETED) {
            throw new RuntimeException("维修中的或已完成的报修单不能取消");
        }
        
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        order.setStatus(RepairOrder.OrderStatus.CANCELLED);
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, oldStatus, RepairOrder.OrderStatus.CANCELLED, 
                userService.getCurrentUser(), "取消报修单");
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder closeOrder(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.EVALUATED) {
            throw new RuntimeException("只有已评价的报修单才能关闭");
        }
        
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        order.setStatus(RepairOrder.OrderStatus.CLOSED);
        order.setClosedAt(LocalDateTime.now());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, oldStatus, RepairOrder.OrderStatus.CLOSED, 
                userService.getCurrentUser(), "关闭报修单");
        
        return savedOrder;
    }
    
    public RepairOrderDTO convertToDTO(RepairOrder order) {
        RepairOrderDTO dto = new RepairOrderDTO();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setTitle(order.getTitle());
        dto.setDescription(order.getDescription());
        dto.setFaultCategory(order.getFaultCategory());
        dto.setLocation(order.getLocation());
        dto.setContactInfo(order.getContactInfo());
        dto.setStatus(order.getStatus() != null ? order.getStatus().name() : null);
        dto.setPriority(order.getPriority() != null ? order.getPriority().name() : null);
        dto.setImageUrls(order.getImageUrls());
        dto.setSubmittedAt(order.getSubmittedAt());
        dto.setAssignedAt(order.getAssignedAt());
        dto.setStartedAt(order.getStartedAt());
        dto.setCompletedAt(order.getCompletedAt());
        dto.setUrgencyCount(order.getUrgencyCount());
        dto.setSolution(order.getSolution());
        dto.setMaterialsUsed(order.getMaterialsUsed());
        dto.setLaborHours(order.getLaborHours());
        
        if (order.getSubmitter() != null) {
            dto.setSubmitterId(order.getSubmitter().getId());
            dto.setSubmitterName(order.getSubmitter().getRealName());
        }
        
        if (order.getAssignedTo() != null) {
            dto.setAssignedToId(order.getAssignedTo().getId());
            dto.setAssignedToName(order.getAssignedTo().getRealName());
        }
        
        if (order.getAsset() != null) {
            dto.setAssetId(order.getAsset().getId());
            dto.setAssetName(order.getAsset().getName());
        }
        
        return dto;
    }
    
    private void addStatusHistory(RepairOrder order, RepairOrder.OrderStatus fromStatus, 
                                   RepairOrder.OrderStatus toStatus, User operator, String remark) {
        StatusHistory history = new StatusHistory();
        history.setRepairOrder(order);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setOperator(operator);
        history.setRemark(remark);
        statusHistoryRepository.save(history);
    }
    
    private void addTransferHistory(RepairOrder order, User fromTechnician, 
                                     User toTechnician, String reason) {
        TransferHistory history = new TransferHistory();
        history.setRepairOrder(order);
        history.setFromTechnician(fromTechnician);
        history.setToTechnician(toTechnician);
        history.setOperator(userService.getCurrentUser());
        history.setReason(reason);
        transferHistoryRepository.save(history);
    }
    
    public RepairOrder getOrderById(Long id) {
        return repairOrderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
    }
    
    public List<RepairOrder> getMySubmittedOrders() {
        User currentUser = userService.getCurrentUser();
        return repairOrderRepository.findBySubmitterOrderByCreatedAtDesc(currentUser);
    }
    
    public List<RepairOrder> getMyAssignedOrders() {
        User currentUser = userService.getCurrentUser();
        return repairOrderRepository.findByAssignedToOrderByCreatedAtDesc(currentUser);
    }
    
    public List<RepairOrder> getAllOrders() {
        return repairOrderRepository.findAll();
    }
    
    public List<StatusHistory> getOrderStatusHistories(Long orderId) {
        return statusHistoryRepository.findByRepairOrderIdOrderByCreatedAt(orderId);
    }
    
    public List<TransferHistory> getOrderTransferHistories(Long orderId) {
        return transferHistoryRepository.findByRepairOrderIdOrderByCreatedAt(orderId);
    }
}
