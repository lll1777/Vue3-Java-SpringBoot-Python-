package com.campus.repair.service;

import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.StatusHistory;
import com.campus.repair.entity.User;
import com.campus.repair.repository.StatusHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderStateMachineService {
    
    @Autowired
    private StatusHistoryRepository statusHistoryRepository;
    
    private static final Map<RepairOrder.OrderStatus, List<RepairOrder.OrderStatus>> ALLOWED_TRANSITIONS = new HashMap<>();
    
    static {
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.PENDING,
            Arrays.asList(RepairOrder.OrderStatus.ASSIGNED, RepairOrder.OrderStatus.CANCELLED));
        
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.ASSIGNED,
            Arrays.asList(RepairOrder.OrderStatus.IN_PROGRESS, RepairOrder.OrderStatus.CANCELLED));
        
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.IN_PROGRESS,
            Arrays.asList(RepairOrder.OrderStatus.COMPLETED));
        
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.COMPLETED,
            Arrays.asList(RepairOrder.OrderStatus.EVALUATED));
        
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.EVALUATED,
            Arrays.asList(RepairOrder.OrderStatus.CLOSED));
        
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.CANCELLED,
            Arrays.asList());
        
        ALLOWED_TRANSITIONS.put(RepairOrder.OrderStatus.CLOSED,
            Arrays.asList());
    }
    
    public boolean canTransition(RepairOrder.OrderStatus fromStatus, RepairOrder.OrderStatus toStatus) {
        List<RepairOrder.OrderStatus> allowedTransitions = ALLOWED_TRANSITIONS.get(fromStatus);
        return allowedTransitions != null && allowedTransitions.contains(toStatus);
    }
    
    @Transactional
    public RepairOrder transition(RepairOrder order, RepairOrder.OrderStatus newStatus, User operator, String remark) {
        RepairOrder.OrderStatus oldStatus = order.getStatus();
        
        if (!canTransition(oldStatus, newStatus)) {
            throw new IllegalStateException(
                String.format("无法从状态 %s 转换到状态 %s", 
                    oldStatus.getDescription(), 
                    newStatus.getDescription())
            );
        }
        
        order.setStatus(newStatus);
        
        updateTimestamps(order, oldStatus, newStatus);
        
        addStatusHistory(order, oldStatus, newStatus, operator, remark);
        
        return order;
    }
    
    private void updateTimestamps(RepairOrder order, RepairOrder.OrderStatus oldStatus, RepairOrder.OrderStatus newStatus) {
        LocalDateTime now = LocalDateTime.now();
        
        switch (newStatus) {
            case ASSIGNED:
                order.setAssignedAt(now);
                break;
            case IN_PROGRESS:
                order.setStartedAt(now);
                break;
            case COMPLETED:
                order.setCompletedAt(now);
                break;
            case CLOSED:
                order.setClosedAt(now);
                break;
            default:
                break;
        }
    }
    
    private void addStatusHistory(RepairOrder order, RepairOrder.OrderStatus fromStatus, 
                                   RepairOrder.OrderStatus toStatus, User operator, String remark) {
        StatusHistory history = new StatusHistory();
        history.setRepairOrder(order);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setOperator(operator);
        history.setRemark(remark);
        history.setCreatedAt(LocalDateTime.now());
        
        statusHistoryRepository.save(history);
    }
    
    public List<RepairOrder.OrderStatus> getNextAllowedStatuses(RepairOrder.OrderStatus currentStatus) {
        return ALLOWED_TRANSITIONS.getOrDefault(currentStatus, List.of());
    }
    
    public String getTransitionValidationMessage(RepairOrder.OrderStatus fromStatus, RepairOrder.OrderStatus toStatus) {
        if (canTransition(fromStatus, toStatus)) {
            return null;
        }
        
        List<RepairOrder.OrderStatus> allowed = getNextAllowedStatuses(fromStatus);
        
        if (allowed.isEmpty()) {
            return String.format("当前状态为 %s，无法进行状态转换", fromStatus.getDescription());
        }
        
        String allowedStatuses = allowed.stream()
            .map(RepairOrder.OrderStatus::getDescription)
            .reduce((a, b) -> a + "、" + b)
            .orElse("");
        
        return String.format("当前状态为 %s，只能转换到：%s", 
            fromStatus.getDescription(), allowedStatuses);
    }
    
    public boolean isActiveStatus(RepairOrder.OrderStatus status) {
        return status == RepairOrder.OrderStatus.PENDING ||
               status == RepairOrder.OrderStatus.ASSIGNED ||
               status == RepairOrder.OrderStatus.IN_PROGRESS;
    }
    
    public boolean isTerminalStatus(RepairOrder.OrderStatus status) {
        return status == RepairOrder.OrderStatus.COMPLETED ||
               status == RepairOrder.OrderStatus.EVALUATED ||
               status == RepairOrder.OrderStatus.CLOSED ||
               status == RepairOrder.OrderStatus.CANCELLED;
    }
}
