package com.campus.repair.service;

import com.campus.repair.dto.RepairOrderDTO;
import com.campus.repair.entity.*;
import com.campus.repair.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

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
    private RoomRepository roomRepository;
    
    @Autowired
    private FaultCategoryRepository faultCategoryRepository;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private OrderStateMachineService stateMachineService;
    
    @Autowired
    private DispatchService dispatchService;
    
    @Autowired
    private AssetMaintenanceRecordRepository maintenanceRecordRepository;
    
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
        RepairOrder order = new RepairOrder();
        order.setOrderNumber(generateOrderNumber());
        order.setTitle(dto.getTitle());
        order.setDescription(dto.getDescription());
        order.setFaultCategory(dto.getFaultCategory());
        order.setLocation(dto.getLocation());
        order.setContactInfo(dto.getContactInfo());
        order.setImageUrls(dto.getImageUrls());
        order.setStatus(RepairOrder.OrderStatus.PENDING);
        order.setSubmittedAt(LocalDateTime.now());
        
        if (dto.getPriority() != null) {
            try {
                order.setPriority(RepairOrder.PriorityLevel.valueOf(dto.getPriority()));
            } catch (IllegalArgumentException e) {
                order.setPriority(RepairOrder.PriorityLevel.NORMAL);
            }
        }
        
        User submitter = userService.getCurrentUser();
        order.setSubmitter(submitter);
        
        if (dto.getAssetId() != null) {
            Asset asset = assetRepository.findById(dto.getAssetId())
                    .orElseThrow(() -> new IllegalArgumentException("资产不存在"));
            
            validateAssetAvailability(asset);
            
            order.setAsset(asset);
            order.setRoom(asset.getRoom());
            
            if (asset.getRoom() != null) {
                order.setLocation(asset.getRoom().getFullRoomName());
            } else {
                order.setLocation(asset.getCurrentLocation());
            }
        } else if (dto.getRoomId() != null) {
            Room room = roomRepository.findById(dto.getRoomId())
                    .orElseThrow(() -> new IllegalArgumentException("房间不存在"));
            order.setRoom(room);
            order.setLocation(room.getFullRoomName());
        }
        
        updateFaultCategoryUsage(dto.getFaultCategory());
        
        RepairOrder savedOrder = repairOrderRepository.save(order);
        
        addStatusHistory(savedOrder, null, RepairOrder.OrderStatus.PENDING, submitter, "报修单创建");
        
        return savedOrder;
    }
    
    private void validateAssetAvailability(Asset asset) {
        if (asset.getStatus() == Asset.AssetStatus.SCRAPPED) {
            throw new IllegalStateException("该资产已报废，无法报修");
        }
        
        long activeOrders = repairOrderRepository.countActiveOrdersByAsset(asset, ACTIVE_STATUSES);
        if (activeOrders > 0) {
            throw new IllegalStateException(
                String.format("资产 %s(%s) 已有正在处理的报修单，请等待当前维修完成",
                    asset.getName(), asset.getAssetCode())
            );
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
        return dispatchService.assignOrder(orderId);
    }
    
    @Transactional
    public RepairOrder manualAssignOrder(Long orderId, Long technicianId) {
        return dispatchService.assignOrder(orderId, technicianId);
    }
    
    @Transactional
    public RepairOrder startRepair(Long orderId) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        User currentUser = userService.getCurrentUser();
        if (order.getAssignedTo() == null || !order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new IllegalStateException("只有被指派的维修人员才能开始维修");
        }
        
        String validationMsg = stateMachineService.getTransitionValidationMessage(
            order.getStatus(), RepairOrder.OrderStatus.IN_PROGRESS);
        if (validationMsg != null) {
            throw new IllegalStateException(validationMsg);
        }
        
        order = stateMachineService.transition(order, RepairOrder.OrderStatus.IN_PROGRESS, currentUser, "开始维修");
        order = repairOrderRepository.save(order);
        
        return order;
    }
    
    @Transactional
    public RepairOrder completeRepair(Long orderId, String solution, String materialsUsed, Double laborHours) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        User currentUser = userService.getCurrentUser();
        if (order.getAssignedTo() == null || !order.getAssignedTo().getId().equals(currentUser.getId())) {
            throw new IllegalStateException("只有被指派的维修人员才能完成维修");
        }
        
        String validationMsg = stateMachineService.getTransitionValidationMessage(
            order.getStatus(), RepairOrder.OrderStatus.COMPLETED);
        if (validationMsg != null) {
            throw new IllegalStateException(validationMsg);
        }
        
        order.setSolution(solution);
        order.setMaterialsUsed(materialsUsed);
        order.setLaborHours(laborHours);
        
        order = stateMachineService.transition(order, RepairOrder.OrderStatus.COMPLETED, currentUser, "完成维修");
        
        if (order.getAsset() != null) {
            Asset asset = order.getAsset();
            asset.setStatus(Asset.AssetStatus.NORMAL);
            asset.setLastMaintenanceDate(LocalDateTime.now());
            assetRepository.save(asset);
            
            createMaintenanceRecord(order, asset, currentUser, solution, laborHours);
        }
        
        order = repairOrderRepository.save(order);
        
        return order;
    }
    
    private void createMaintenanceRecord(RepairOrder order, Asset asset, User technician, 
                                          String solution, Double laborHours) {
        AssetMaintenanceRecord record = new AssetMaintenanceRecord();
        record.setAsset(asset);
        record.setRepairOrder(order);
        record.setTechnician(technician);
        record.setFaultDescription(order.getDescription());
        record.setSolution(solution);
        record.setLaborHours(laborHours);
        record.setResult(AssetMaintenanceRecord.MaintenanceResult.REPAIRED);
        
        maintenanceRecordRepository.save(record);
    }
    
    @Transactional
    public RepairOrder transferOrder(Long orderId, Long targetTechnicianId, String reason) {
        return dispatchService.reassignOrder(orderId, targetTechnicianId, reason);
    }
    
    @Transactional
    public RepairOrder urgeOrder(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        if (stateMachineService.isTerminalStatus(order.getStatus())) {
            throw new IllegalStateException("已完成的报修单不能催单");
        }
        
        User currentUser = userService.getCurrentUser();
        if (!order.getSubmitter().getId().equals(currentUser.getId())) {
            throw new IllegalStateException("只有提交人才能催单");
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
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        String validationMsg = stateMachineService.getTransitionValidationMessage(
            order.getStatus(), RepairOrder.OrderStatus.CANCELLED);
        if (validationMsg != null) {
            throw new IllegalStateException(validationMsg);
        }
        
        User currentUser = userService.getCurrentUser();
        
        order = stateMachineService.transition(order, RepairOrder.OrderStatus.CANCELLED, currentUser, "取消报修单");
        
        if (order.getAsset() != null && order.getAsset().getStatus() == Asset.AssetStatus.IN_MAINTENANCE) {
            Asset asset = order.getAsset();
            asset.setStatus(Asset.AssetStatus.NORMAL);
            assetRepository.save(asset);
        }
        
        order = repairOrderRepository.save(order);
        
        return order;
    }
    
    @Transactional
    public RepairOrder closeOrder(Long orderId) {
        RepairOrder order = repairOrderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + orderId));
        
        String validationMsg = stateMachineService.getTransitionValidationMessage(
            order.getStatus(), RepairOrder.OrderStatus.CLOSED);
        if (validationMsg != null) {
            throw new IllegalStateException(validationMsg);
        }
        
        User currentUser = userService.getCurrentUser();
        
        order = stateMachineService.transition(order, RepairOrder.OrderStatus.CLOSED, currentUser, "关闭报修单");
        order = repairOrderRepository.save(order);
        
        return order;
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
    
    public RepairOrder getOrderById(Long id) {
        return repairOrderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("报修单不存在：" + id));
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
    
    public List<AssetMaintenanceRecord> getAssetMaintenanceRecords(Long assetId) {
        return maintenanceRecordRepository.findByAssetIdOrderByCreatedAtDesc(assetId);
    }
}
