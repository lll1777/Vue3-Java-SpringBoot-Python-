package com.campus.repair.service;

import com.campus.repair.entity.RepairOrder;
import com.campus.repair.repository.AssetRepository;
import com.campus.repair.repository.InventoryRepository;
import com.campus.repair.repository.RepairOrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatisticsService {
    
    @Autowired
    private RepairOrderRepository repairOrderRepository;
    
    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
    private InventoryRepository inventoryRepository;
    
    public Map<String, Object> getDashboardStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("totalOrders", repairOrderRepository.count());
        
        stats.put("pendingOrders", repairOrderRepository.countByStatus(RepairOrder.OrderStatus.PENDING));
        stats.put("inProgressOrders", repairOrderRepository.countByStatus(RepairOrder.OrderStatus.IN_PROGRESS));
        stats.put("completedOrders", repairOrderRepository.countByStatus(RepairOrder.OrderStatus.COMPLETED));
        
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = LocalDateTime.of(today, LocalTime.MIN);
        LocalDateTime endOfDay = LocalDateTime.of(today, LocalTime.MAX);
        stats.put("todayOrders", repairOrderRepository.countByCreatedAtBetween(startOfDay, endOfDay));
        
        LocalDate weekStart = today.minusDays(6);
        LocalDateTime weekStartDateTime = LocalDateTime.of(weekStart, LocalTime.MIN);
        stats.put("weekOrders", repairOrderRepository.countByCreatedAtBetween(weekStartDateTime, endOfDay));
        
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDateTime monthStartDateTime = LocalDateTime.of(monthStart, LocalTime.MIN);
        stats.put("monthOrders", repairOrderRepository.countByCreatedAtBetween(monthStartDateTime, endOfDay));
        
        stats.put("totalAssets", assetRepository.count());
        stats.put("faultyAssets", assetRepository.countByStatus(com.campus.repair.entity.Asset.AssetStatus.FAULTY));
        stats.put("inMaintenanceAssets", assetRepository.countByStatus(com.campus.repair.entity.Asset.AssetStatus.IN_MAINTENANCE));
        
        stats.put("lowStockItems", inventoryRepository.findLowStockItems().size());
        
        return stats;
    }
    
    public List<Object[]> getFaultCategoryStatistics() {
        return repairOrderRepository.countByFaultCategory();
    }
    
    public List<Object[]> getAssetCategoryStatistics() {
        return assetRepository.countByCategory();
    }
    
    public List<Object[]> getInventoryCategoryStatistics() {
        return inventoryRepository.countByCategory();
    }
}
