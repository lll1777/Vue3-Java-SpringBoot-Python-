package com.campus.repair.controller;

import com.campus.repair.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {
    
    @Autowired
    private StatisticsService statisticsService;
    
    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAINTENANCE')")
    public ResponseEntity<Map<String, Object>> getDashboardStatistics() {
        Map<String, Object> stats = statisticsService.getDashboardStatistics();
        return ResponseEntity.ok(stats);
    }
    
    @GetMapping("/fault-categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAINTENANCE')")
    public ResponseEntity<List<Object[]>> getFaultCategoryStatistics() {
        List<Object[]> stats = statisticsService.getFaultCategoryStatistics();
        return ResponseEntity.ok(stats);
    }
    
    @GetMapping("/asset-categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAINTENANCE')")
    public ResponseEntity<List<Object[]>> getAssetCategoryStatistics() {
        List<Object[]> stats = statisticsService.getAssetCategoryStatistics();
        return ResponseEntity.ok(stats);
    }
    
    @GetMapping("/inventory-categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAINTENANCE')")
    public ResponseEntity<List<Object[]>> getInventoryCategoryStatistics() {
        List<Object[]> stats = statisticsService.getInventoryCategoryStatistics();
        return ResponseEntity.ok(stats);
    }
}
