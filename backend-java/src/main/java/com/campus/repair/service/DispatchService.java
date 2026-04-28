package com.campus.repair.service;

import com.campus.repair.entity.*;
import com.campus.repair.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DispatchService {
    
    private static final Logger logger = LoggerFactory.getLogger(DispatchService.class);
    
    @Autowired
    private RepairOrderRepository repairOrderRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private DispatchLockRepository dispatchLockRepository;
    
    @Autowired
    private SkillRepository skillRepository;
    
    @Autowired
    private UserService userService;
    
    private static final int LOCK_EXPIRY_MINUTES = 5;
    
    private static final List<RepairOrder.OrderStatus> ACTIVE_STATUSES = Arrays.asList(
            RepairOrder.OrderStatus.PENDING,
            RepairOrder.OrderStatus.ASSIGNED,
            RepairOrder.OrderStatus.IN_PROGRESS
    );
    
    @Transactional
    public boolean acquireDispatchLock(Long repairOrderId, Long technicianId, String operator) {
        logger.info("Attempting to acquire dispatch lock for order {} by technician {}", repairOrderId, technicianId);
        
        Optional<DispatchLock> existingLock = dispatchLockRepository.findActiveLockByRepairOrderId(
                repairOrderId, LocalDateTime.now()
        );
        
        if (existingLock.isPresent()) {
            DispatchLock lock = existingLock.get();
            if (lock.getTechnicianId().equals(technicianId)) {
                logger.info("Technician {} already holds lock for order {}", technicianId, repairOrderId);
                return true;
            }
            logger.warn("Failed to acquire lock for order {}: already held by technician {}", 
                    repairOrderId, lock.getTechnicianId());
            return false;
        }
        
        DispatchLock newLock = new DispatchLock();
        newLock.setRepairOrderId(repairOrderId);
        newLock.setTechnicianId(technicianId);
        newLock.setLockKey(generateLockKey(repairOrderId, technicianId));
        newLock.setAcquiredAt(LocalDateTime.now());
        newLock.setExpiredAt(LocalDateTime.now().plusMinutes(LOCK_EXPIRY_MINUTES));
        newLock.setReleased(false);
        
        try {
            dispatchLockRepository.save(newLock);
            logger.info("Acquired dispatch lock for order {} by technician {}", repairOrderId, technicianId);
            return true;
        } catch (Exception e) {
            logger.error("Failed to acquire dispatch lock: {}", e.getMessage());
            return false;
        }
    }
    
    @Transactional
    public void releaseDispatchLock(Long repairOrderId) {
        logger.info("Releasing dispatch lock for order {}", repairOrderId);
        dispatchLockRepository.releaseAllLocksForOrder(repairOrderId, LocalDateTime.now());
    }
    
    @Transactional(readOnly = true)
    public boolean hasActiveLock(Long repairOrderId) {
        return dispatchLockRepository.existsByRepairOrderIdAndReleasedFalse(repairOrderId);
    }
    
    private String generateLockKey(Long repairOrderId, Long technicianId) {
        return "dispatch:" + repairOrderId + ":" + technicianId + ":" + System.currentTimeMillis();
    }
    
    @Transactional
    public Optional<User> findBestTechnicianForOrder(RepairOrder order) {
        logger.info("Finding best technician for order: {}", order.getOrderNumber());
        
        String requiredSkillCode = order.getRequiredSkillCode();
        if (requiredSkillCode == null) {
            requiredSkillCode = order.determineRequiredSkillCode(order.getFaultCategory());
        }
        
        List<User> maintenanceWorkers = userService.getMaintenanceWorkers();
        if (maintenanceWorkers.isEmpty()) {
            logger.warn("No maintenance workers available");
            return Optional.empty();
        }
        
        List<User> eligibleTechnicians = maintenanceWorkers.stream()
                .filter(User::getEnabled)
                .filter(tech -> isEligibleForOrder(tech, requiredSkillCode))
                .collect(Collectors.toList());
        
        if (eligibleTechnicians.isEmpty()) {
            logger.warn("No eligible technicians found for skill: {}, falling back to all available workers", 
                    requiredSkillCode);
            eligibleTechnicians = maintenanceWorkers.stream()
                    .filter(User::getEnabled)
                    .collect(Collectors.toList());
        }
        
        if (eligibleTechnicians.isEmpty()) {
            logger.warn("No available technicians at all");
            return Optional.empty();
        }
        
        Map<User, Integer> workloadMap = calculateWorkload(eligibleTechnicians);
        
        User bestTechnician = selectBestTechnician(eligibleTechnicians, workloadMap, requiredSkillCode);
        
        if (bestTechnician != null) {
            logger.info("Selected technician: {} for order: {} with skill: {}", 
                    bestTechnician.getRealName(), order.getOrderNumber(), requiredSkillCode);
        }
        
        return Optional.ofNullable(bestTechnician);
    }
    
    private boolean isEligibleForOrder(User technician, String requiredSkillCode) {
        if (Skill.SKILL_GENERAL.equals(requiredSkillCode)) {
            return true;
        }
        
        if (technician.getSkills() == null || technician.getSkills().isEmpty()) {
            return false;
        }
        
        return technician.getSkills().stream()
                .anyMatch(skill -> skill.getCode().equals(requiredSkillCode) || Skill.SKILL_GENERAL.equals(skill.getCode()));
    }
    
    private Map<User, Integer> calculateWorkload(List<User> technicians) {
        Map<User, Integer> workloadMap = new HashMap<>();
        
        for (User technician : technicians) {
            long activeOrders = repairOrderRepository.countActiveOrdersByTechnicianId(
                    technician.getId(), ACTIVE_STATUSES
            );
            workloadMap.put(technician, (int) activeOrders);
        }
        
        return workloadMap;
    }
    
    private User selectBestTechnician(List<User> technicians, 
                                        Map<User, Integer> workloadMap, 
                                        String requiredSkillCode) {
        List<User> sortedTechnicians = technicians.stream()
                .sorted(Comparator.comparingInt(tech -> {
                    int workload = workloadMap.getOrDefault(tech, 0);
                    boolean hasMatchingSkill = tech.getSkills() != null && 
                            tech.getSkills().stream().anyMatch(s -> s.getCode().equals(requiredSkillCode));
                    return (hasMatchingSkill ? 0 : 1000) + workload;
                }))
                .collect(Collectors.toList());
        
        for (User technician : sortedTechnicians) {
            int workload = workloadMap.getOrDefault(technician, 0);
            int maxWorkload = technician.getMaxWorkload() != null ? technician.getMaxWorkload() : 10;
            
            if (workload < maxWorkload) {
                return technician;
            }
        }
        
        if (!sortedTechnicians.isEmpty()) {
            logger.warn("All technicians are overloaded. Selecting the one with least workload.");
            return sortedTechnicians.get(0);
        }
        
        return null;
    }
    
    @Transactional
    public void cleanupExpiredLocks() {
        int deleted = dispatchLockRepository.deleteExpiredLocks(LocalDateTime.now());
        if (deleted > 0) {
            logger.info("Cleaned up {} expired dispatch locks", deleted);
        }
    }
    
    @Transactional
    public boolean validateAndPrepareForDispatch(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (!order.isAssignable()) {
            logger.warn("Order {} is not assignable. Current status: {}", orderId, order.getStatus());
            return false;
        }
        
        if (order.getAsset() != null) {
            long activeAssetOrders = repairOrderRepository.countActiveOrdersByAssetId(
                    order.getAsset().getId(), ACTIVE_STATUSES
            );
            if (activeAssetOrders > 1) {
                logger.warn("Asset {} has {} active orders. Potential duplicate assignment.", 
                        order.getAsset().getId(), activeAssetOrders);
            }
        }
        
        return true;
    }
    
    @Transactional
    public List<User> getAvailableTechniciansForSkill(String skillCode) {
        List<User> maintenanceWorkers = userService.getMaintenanceWorkers();
        
        return maintenanceWorkers.stream()
                .filter(User::getEnabled)
                .filter(tech -> isEligibleForOrder(tech, skillCode))
                .sorted(Comparator.comparingInt(tech -> {
                    long activeOrders = repairOrderRepository.countActiveOrdersByTechnicianId(
                            tech.getId(), ACTIVE_STATUSES
                    );
                    return (int) activeOrders;
                }))
                .collect(Collectors.toList());
    }
    
    public Map<String, Object> getWorkloadStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        List<User> maintenanceWorkers = userService.getMaintenanceWorkers();
        
        List<Map<String, Object>> technicianWorkloads = maintenanceWorkers.stream()
                .filter(User::getEnabled)
                .map(tech -> {
                    Map<String, Object> techStats = new HashMap<>();
                    techStats.put("id", tech.getId());
                    techStats.put("name", tech.getRealName());
                    techStats.put("skills", tech.getSkills() != null ? 
                            tech.getSkills().stream().map(Skill::getName).collect(Collectors.toList()) : 
                            Collections.emptyList());
                    long activeOrders = repairOrderRepository.countActiveOrdersByTechnicianId(
                            tech.getId(), ACTIVE_STATUSES
                    );
                    techStats.put("activeOrders", activeOrders);
                    techStats.put("maxWorkload", tech.getMaxWorkload() != null ? tech.getMaxWorkload() : 10);
                    techStats.put("utilization", (double) activeOrders / 
                            (tech.getMaxWorkload() != null ? tech.getMaxWorkload() : 10));
                    return techStats;
                })
                .collect(Collectors.toList());
        
        stats.put("technicians", technicianWorkloads);
        stats.put("totalTechnicians", technicianWorkloads.size());
        
        long totalActiveOrders = repairOrderRepository.countByStatus(RepairOrder.OrderStatus.PENDING) +
                repairOrderRepository.countByStatus(RepairOrder.OrderStatus.ASSIGNED) +
                repairOrderRepository.countByStatus(RepairOrder.OrderStatus.IN_PROGRESS);
        
        stats.put("totalActiveOrders", totalActiveOrders);
        
        return stats;
    }
}
