package com.campus.repair.controller;

import com.campus.repair.dto.RepairOrderDTO;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.StatusHistory;
import com.campus.repair.entity.TransferHistory;
import com.campus.repair.service.RepairOrderService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/repair-orders")
public class RepairOrderController {
    
    @Autowired
    private RepairOrderService repairOrderService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<RepairOrderDTO> createRepairOrder(@Valid @RequestBody RepairOrderDTO dto) {
        RepairOrder order = repairOrderService.createRepairOrder(dto);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RepairOrderDTO>> getAllOrders() {
        List<RepairOrder> orders = repairOrderService.getAllOrders();
        List<RepairOrderDTO> dtos = orders.stream()
                .map(repairOrderService::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    @GetMapping("/my-submitted")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<RepairOrderDTO>> getMySubmittedOrders() {
        List<RepairOrder> orders = repairOrderService.getMySubmittedOrders();
        List<RepairOrderDTO> dtos = orders.stream()
                .map(repairOrderService::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    @GetMapping("/my-assigned")
    @PreAuthorize("hasRole('MAINTENANCE') or hasRole('ADMIN')")
    public ResponseEntity<List<RepairOrderDTO>> getMyAssignedOrders() {
        List<RepairOrder> orders = repairOrderService.getMyAssignedOrders();
        List<RepairOrderDTO> dtos = orders.stream()
                .map(repairOrderService::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<RepairOrderDTO> getOrderById(@PathVariable Long id) {
        RepairOrder order = repairOrderService.getOrderById(id);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/auto-assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RepairOrderDTO> autoAssignOrder(@PathVariable Long id) {
        RepairOrder order = repairOrderService.autoAssignOrder(id);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/manual-assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RepairOrderDTO> manualAssignOrder(
            @PathVariable Long id,
            @RequestParam Long technicianId) {
        RepairOrder order = repairOrderService.manualAssignOrder(id, technicianId);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('MAINTENANCE') or hasRole('ADMIN')")
    public ResponseEntity<RepairOrderDTO> startRepair(@PathVariable Long id) {
        RepairOrder order = repairOrderService.startRepair(id);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('MAINTENANCE') or hasRole('ADMIN')")
    public ResponseEntity<RepairOrderDTO> completeRepair(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> params) {
        String solution = params != null ? (String) params.get("solution") : null;
        String materialsUsed = params != null ? (String) params.get("materialsUsed") : null;
        Double laborHours = params != null && params.get("laborHours") != null 
                ? ((Number) params.get("laborHours")).doubleValue() : null;
        
        RepairOrder order = repairOrderService.completeRepair(id, solution, materialsUsed, laborHours);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/transfer")
    @PreAuthorize("hasRole('MAINTENANCE') or hasRole('ADMIN')")
    public ResponseEntity<RepairOrderDTO> transferOrder(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params) {
        Long targetTechnicianId = ((Number) params.get("targetTechnicianId")).longValue();
        String reason = (String) params.get("reason");
        
        RepairOrder order = repairOrderService.transferOrder(id, targetTechnicianId, reason);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/urge")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<RepairOrderDTO> urgeOrder(@PathVariable Long id) {
        RepairOrder order = repairOrderService.urgeOrder(id);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<RepairOrderDTO> cancelOrder(@PathVariable Long id) {
        RepairOrder order = repairOrderService.cancelOrder(id);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RepairOrderDTO> closeOrder(@PathVariable Long id) {
        RepairOrder order = repairOrderService.closeOrder(id);
        return ResponseEntity.ok(repairOrderService.convertToDTO(order));
    }
    
    @GetMapping("/{id}/status-history")
    public ResponseEntity<List<StatusHistory>> getOrderStatusHistories(@PathVariable Long id) {
        List<StatusHistory> histories = repairOrderService.getOrderStatusHistories(id);
        return ResponseEntity.ok(histories);
    }
    
    @GetMapping("/{id}/transfer-history")
    public ResponseEntity<List<TransferHistory>> getOrderTransferHistories(@PathVariable Long id) {
        List<TransferHistory> histories = repairOrderService.getOrderTransferHistories(id);
        return ResponseEntity.ok(histories);
    }
}
