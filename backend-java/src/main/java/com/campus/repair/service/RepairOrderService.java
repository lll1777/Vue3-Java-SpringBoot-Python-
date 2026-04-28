package com.campus.repair.service;

import com.campus.repair.dto.RepairOrderDTO;
import com.campus.repair.entity.*;
import com.campus.repair.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RepairOrderService {
    
    private static final Logger logger = LoggerFactory.getLogger(RepairOrderService.class);
    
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
    private AssetMaintenanceHistoryRepository assetMaintenanceHistoryRepository;
    
    @Autowired
    private RepairMaterialUsageRepository materialUsageRepository;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private DispatchService dispatchService;
    
    private final Random random = new Random();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    
    private static final List<RepairOrder.OrderStatus> ACTIVE_STATUSES = Arrays.asList(
            RepairOrder.OrderStatus.PENDING,
            RepairOrder.OrderStatus.ASSIGNED,
            RepairOrder.OrderStatus.IN_PROGRESS
    );
    
    public String generateOrderNumber() {
        String timestamp = LocalDateTime.now().format(formatter);
        String randomStr = String.format("%04d", random.nextInt(10000));
        return "BX" + timestamp + randomStr;
    }
    
    @Transactional
    public RepairOrder createRepairOrder(RepairOrderDTO dto) {
        logger.info("Creating repair order with title: {}", dto.getTitle());
        
        validateCreateRequest(dto);
        
        RepairOrder order = new RepairOrder();
        order.setOrderNumber(generateOrderNumber());
        order.setTitle(dto.getTitle());
        order.setDescription(dto.getDescription());
        order.setFaultCategory(dto.getFaultCategory());
        order.setLocation(dto.getLocation());
        order.setContactInfo(dto.getContactInfo());
        order.setImageUrls(dto.getImageUrls());
        order.setStatus(RepairOrder.OrderStatus.PENDING);
        
        String requiredSkillCode = order.determineRequiredSkillCode(dto.getFaultCategory());
        order.setRequiredSkillCode(requiredSkillCode);
        logger.info("Determined required skill: {} for fault category: {}", requiredSkillCode, dto.getFaultCategory());
        
        if (dto.getPriority() != null) {
            order.setPriority(RepairOrder.PriorityLevel.valueOf(dto.getPriority()));
        }
        
        User submitter = userService.getCurrentUser();
        order.setSubmitter(submitter);
        
        if (dto.getAssetId() != null) {
            Asset asset = assetRepository.findById(dto.getAssetId())
                    .orElseThrow(() -> new RuntimeException("资产不存在: " + dto.getAssetId()));
            
            validateAssetForRepair(asset);
            
            order.setAsset(asset);
            if (asset.getRoom() != null) {
                order.setRoom(asset.getRoom());
            }
            
            if (asset.getLocation() != null && dto.getLocation() == null) {
                order.setLocation(asset.getLocation());
            }
        }
        
        updateFaultCategoryUsage(dto.getFaultCategory());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, null, RepairOrder.OrderStatus.PENDING, submitter, "报修单创建");
        
        logger.info("Created repair order: {}", savedOrder.getOrderNumber());
        
        return savedOrder;
    }
    
    private void validateCreateRequest(RepairOrderDTO dto) {
        if (dto.getTitle() == null || dto.getTitle().trim().isEmpty()) {
            throw new RuntimeException("报修标题不能为空");
        }
        if (dto.getFaultCategory() == null || dto.getFaultCategory().trim().isEmpty()) {
            throw new RuntimeException("故障分类不能为空");
        }
        if (dto.getContactInfo() == null || dto.getContactInfo().trim().isEmpty()) {
            throw new RuntimeException("联系方式不能为空");
        }
    }
    
    private void validateAssetForRepair(Asset asset) {
        if (asset.isInMaintenance()) {
            throw new RuntimeException("该资产正在维修中，不能重复报修");
        }
        
        if (asset.getStatus() == Asset.AssetStatus.SCRAPPED) {
            throw new RuntimeException("该资产已报废，无法报修");
        }
        
        long activeOrders = repairOrderRepository.countActiveOrdersByAssetId(asset.getId(), ACTIVE_STATUSES);
        if (activeOrders > 0) {
            throw new RuntimeException("该资产已有 " + activeOrders + " 个活跃报修单，请等待当前维修完成后再报修");
        }
    }
    
    private void updateFaultCategoryUsage(String categoryName) {
        faultCategoryRepository.findByName(categoryName).ifPresent(category -> {
            category.setUsageCount(category.getUsageCount() + 1);
            faultCategoryRepository.save(category);
        });
    }
    
    @Transactional
    public RepairOrder autoAssignOrder(Long orderId) {
        logger.info("Starting auto-assign process for order: {}", orderId);
        
        if (!dispatchService.validateAndPrepareForDispatch(orderId)) {
            throw new RuntimeException("报修单状态不允许派单");
        }
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (!order.isAssignable()) {
            throw new RuntimeException("当前状态不支持自动派单: " + order.getStatus());
        }
        
        Optional<User> bestTechnicianOpt = dispatchService.findBestTechnicianForOrder(order);
        
        if (bestTechnicianOpt.isEmpty()) {
            logger.warn("No suitable technician found for order: {}", order.getOrderNumber());
            throw new RuntimeException("没有可用的维修人员，请稍后再试");
        }
        
        User bestTechnician = bestTechnicianOpt.get();
        
        if (!dispatchService.acquireDispatchLock(orderId, bestTechnician.getId(), "AUTO_DISPATCH")) {
            logger.warn("Failed to acquire dispatch lock for order: {}, retrying...", orderId);
            return retryAutoAssign(orderId);
        }
        
        try {
            return performAssignment(order, bestTechnician, "系统自动派单");
        } finally {
            dispatchService.releaseDispatchLock(orderId);
        }
    }
    
    private RepairOrder retryAutoAssign(Long orderId) {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        if (!dispatchService.validateAndPrepareForDispatch(orderId)) {
            RepairOrder order = repairOrderRepository.findById(orderId)
                    .orElseThrow(() -> new RuntimeException("报修单不存在"));
            if (order.getStatus() == RepairOrder.OrderStatus.ASSIGNED) {
                logger.info("Order {} has been assigned by another process", orderId);
                return order;
            }
        }
        
        throw new RuntimeException("派单失败，请稍后重试");
    }
    
    @Transactional
    public RepairOrder manualAssignOrder(Long orderId, Long technicianId) {
        logger.info("Starting manual assign process for order: {} to technician: {}", orderId, technicianId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.PENDING && 
            order.getStatus() != RepairOrder.OrderStatus.ASSIGNED) {
            throw new RuntimeException("当前状态不支持派单: " + order.getStatus());
        }
        
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new RuntimeException("维修人员不存在"));
        
        if (!technician.getEnabled()) {
            throw new RuntimeException("该维修人员已被禁用");
        }
        
        if (order.getAssignedTo() != null && order.getAssignedTo().getId().equals(technicianId)) {
            logger.info("Order {} is already assigned to technician {}", orderId, technicianId);
            return order;
        }
        
        if (!dispatchService.acquireDispatchLock(orderId, technicianId, "MANUAL_DISPATCH")) {
            throw new RuntimeException("派单操作正在进行中，请稍后再试");
        }
        
        try {
            RepairOrder.OrderStatus oldStatus = order.getStatus();
            
            if (order.getAssignedTo() != null && !order.getAssignedTo().getId().equals(technicianId)) {
                addTransferHistory(order, order.getAssignedTo(), technician, "手动转派");
            }
            
            return performAssignment(order, technician, "手动派单给: " + technician.getRealName());
        } finally {
            dispatchService.releaseDispatchLock(orderId);
        }
    }
    
    private RepairOrder performAssignment(RepairOrder order, User technician, String reason) {
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        
        order.setAssignedTo(technician);
        order.setStatus(RepairOrder.OrderStatus.ASSIGNED);
        order.setAssignedAt(LocalDateTime.now());
        
        if (order.getAsset() != null) {
            Asset asset = order.getAsset();
            asset.setStatus(Asset.AssetStatus.IN_MAINTENANCE);
            assetRepository.save(asset);
            logger.info("Updated asset {} status to IN_MAINTENANCE", asset.getId());
        }
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, oldStatus, 
                RepairOrder.OrderStatus.ASSIGNED, userService.getCurrentUser(), 
                reason + technician.getRealName());
        
        logger.info("Successfully assigned order {} to technician {}", 
                savedOrder.getOrderNumber(), technician.getRealName());
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder startRepair(Long orderId) {
        logger.info("Starting repair for order: {}", orderId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.ASSIGNED) {
            throw new RuntimeException("只有已派单状态的报修单才能开始维修，当前状态: " + order.getStatus());
        }
        
        if (!order.canTransitionTo(RepairOrder.OrderStatus.IN_PROGRESS)) {
            throw new RuntimeException("状态流转无效: " + order.getStatus() + " -> " + RepairOrder.OrderStatus.IN_PROGRESS);
        }
        
        User currentUser = userService.getCurrentUser();
        if (order.getAssignedTo() == null || !order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有被指派的维修人员才能开始维修");
        }
        
        order.setStatus(RepairOrder.OrderStatus.IN_PROGRESS);
        order.setStartedAt(LocalDateTime.now());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, RepairOrder.OrderStatus.ASSIGNED, 
                RepairOrder.OrderStatus.IN_PROGRESS, currentUser, "开始维修");
        
        logger.info("Repair started for order: {} by technician: {}", 
                savedOrder.getOrderNumber(), currentUser.getRealName());
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder completeRepair(Long orderId, String solution, String materialsUsed, Double laborHours) {
        logger.info("Completing repair for order: {}", orderId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.IN_PROGRESS) {
            throw new RuntimeException("只有维修中状态的报修单才能完成维修，当前状态: " + order.getStatus());
        }
        
        if (!order.canTransitionTo(RepairOrder.OrderStatus.COMPLETED)) {
            throw new RuntimeException("状态流转无效: " + order.getStatus() + " -> " + RepairOrder.OrderStatus.COMPLETED);
        }
        
        User currentUser = userService.getCurrentUser();
        if (order.getAssignedTo() == null || !order.getAssignedTo().getId().equals(currentUser.getId())) {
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
            
            createMaintenanceHistory(asset, order, solution, laborHours, currentUser);
        }
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, RepairOrder.OrderStatus.IN_PROGRESS, 
                RepairOrder.OrderStatus.COMPLETED, currentUser, "完成维修");
        
        logger.info("Repair completed for order: {} by technician: {}", 
                savedOrder.getOrderNumber(), currentUser.getRealName());
        
        return savedOrder;
    }
    
    private void createMaintenanceHistory(Asset asset, RepairOrder order, String solution, 
                                           Double laborHours, User technician) {
        AssetMaintenanceHistory history = new AssetMaintenanceHistory();
        history.setAsset(asset);
        history.setRepairOrder(order);
        history.setType("REPAIR");
        history.setDescription("报修单维修: " + order.getTitle());
        history.setSolution(solution);
        history.setLaborHours(laborHours != null ? laborHours : 0.0);
        history.setTechnician(technician);
        history.setStartTime(order.getStartedAt());
        history.setEndTime(order.getCompletedAt());
        history.setCreatedAt(LocalDateTime.now());
        
        assetMaintenanceHistoryRepository.save(history);
        logger.info("Created maintenance history for asset: {}", asset.getId());
    }
    
    @Transactional
    public RepairOrder transferOrder(Long orderId, Long targetTechnicianId, String reason) {
        logger.info("Transferring order: {} to technician: {}", orderId, targetTechnicianId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.ASSIGNED && 
            order.getStatus() != RepairOrder.OrderStatus.IN_PROGRESS) {
            throw new RuntimeException("当前状态不支持转派: " + order.getStatus());
        }
        
        User currentUser = userService.getCurrentUser();
        if (order.getAssignedTo() == null || !order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有被指派的维修人员才能转派工单");
        }
        
        User targetTechnician = userRepository.findById(targetTechnicianId)
                .orElseThrow(() -> new RuntimeException("目标维修人员不存在"));
        
        if (!targetTechnician.getEnabled()) {
            throw new RuntimeException("目标维修人员已被禁用");
        }
        
        if (targetTechnician.getId().equals(currentUser.getId())) {
            throw new RuntimeException("不能转派给自己");
        }
        
        if (!dispatchService.acquireDispatchLock(orderId, targetTechnicianId, "TRANSFER")) {
            throw new RuntimeException("转派操作正在进行中，请稍后再试");
        }
        
        try {
            addTransferHistory(order, order.getAssignedTo(), targetTechnician, reason);
            
            order.setPreviousTechnician(order.getAssignedTo());
            order.setAssignedTo(targetTechnician);
            
            RepairOrder savedOrder = repairOrderRepository.save(order);
            
            addStatusHistory(savedOrder, order.getStatus(), order.getStatus(), 
                    currentUser, "转派给: " + targetTechnician.getRealName() + "，原因: " + reason);
            
            logger.info("Order {} transferred from {} to {}", 
                    orderId, currentUser.getId(), targetTechnicianId);
            
            return savedOrder;
        } finally {
            dispatchService.releaseDispatchLock(orderId);
        }
    }
    
    @Transactional
    public RepairOrder urgeOrder(Long orderId) {
        logger.info("Urging order: {}", orderId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.isInTerminalStatus()) {
            throw new RuntimeException("已完成的报修单不能催单，当前状态: " + order.getStatus());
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
        
        logger.info("Order {} urged {} times", orderId, savedOrder.getUrgencyCount());
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder cancelOrder(Long orderId) {
        logger.info("Cancelling order: {}", orderId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() == RepairOrder.OrderStatus.IN_PROGRESS || 
            order.getStatus() == RepairOrder.OrderStatus.COMPLETED) {
            throw new RuntimeException("维修中的或已完成的报修单不能取消，当前状态: " + order.getStatus());
        }
        
        if (!order.canTransitionTo(RepairOrder.OrderStatus.CANCELLED)) {
            throw new RuntimeException("状态流转无效: " + order.getStatus() + " -> " + RepairOrder.OrderStatus.CANCELLED);
        }
        
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        order.setStatus(RepairOrder.OrderStatus.CANCELLED);
        
        if (order.getAsset() != null && order.getAsset().isInMaintenance()) {
            Asset asset = order.getAsset();
            asset.setStatus(Asset.AssetStatus.NORMAL);
            assetRepository.save(asset);
        }
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, oldStatus, RepairOrder.OrderStatus.CANCELLED, 
                userService.getCurrentUser(), "取消报修单");
        
        logger.info("Order {} cancelled", orderId);
        
        return savedOrder;
    }
    
    @Transactional
    public RepairOrder closeOrder(Long orderId) {
        logger.info("Closing order: {}", orderId);
        
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.EVALUATED) {
            throw new RuntimeException("只有已评价的报修单才能关闭，当前状态: " + order.getStatus());
        }
        
        if (!order.canTransitionTo(RepairOrder.OrderStatus.CLOSED)) {
            throw new RuntimeException("状态流转无效: " + order.getStatus() + " -> " + RepairOrder.OrderStatus.CLOSED);
        }
        
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        order.setStatus(RepairOrder.OrderStatus.CLOSED);
        order.setClosedAt(LocalDateTime.now());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, oldStatus, RepairOrder.OrderStatus.CLOSED, 
                userService.getCurrentUser(), "关闭报修单");
        
        logger.info("Order {} closed", orderId);
        
        return savedOrder;
    }
    
    public RepairOrderDTO convertToDTO(RepairOrder order) {
        RepairOrderDTO dto = new RepairOrderDTO();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setTitle(order.getTitle());
        dto.setDescription(order.getDescription());
        dto.setFaultCategory(order.getFaultCategory());
        dto.setRequiredSkillCode(order.getRequiredSkillCode());
        dto.setLocation(order.getLocation());
        dto.setContactInfo(order.getContactInfo());
        dto.setStatus(order.getStatus() != null ? order.getStatus().name() : null);
        dto.setStatusDescription(order.getStatus() != null ? order.getStatus().getDescription() : null);
        dto.setPriority(order.getPriority() != null ? order.getPriority().name() : null);
        dto.setPriorityDescription(order.getPriority() != null ? order.getPriority().getDescription() : null);
        dto.setImageUrls(order.getImageUrls());
        dto.setSubmittedAt(order.getSubmittedAt());
        dto.setAssignedAt(order.getAssignedAt());
        dto.setStartedAt(order.getStartedAt());
        dto.setCompletedAt(order.getCompletedAt());
        dto.setUrgencyCount(order.getUrgencyCount());
        dto.setSolution(order.getSolution());
        dto.setMaterialsUsed(order.getMaterialsUsed());
        dto.setLaborHours(order.getLaborHours());
        dto.setValidNextStatuses(order.getValidNextStatuses().stream()
                .map(RepairOrder.OrderStatus::name)
                .collect(Collectors.toList()));
        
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
            dto.setAssetCode(order.getAsset().getAssetCode());
        }
        
        if (order.getRoom() != null) {
            dto.setRoomId(order.getRoom().getId());
            dto.setRoomName(order.getRoom().getFullRoomName());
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
