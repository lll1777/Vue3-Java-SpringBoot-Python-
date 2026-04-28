package com.campus.repair.controller;

import com.campus.repair.dto.InventoryDTO;
import com.campus.repair.entity.Inventory;
import com.campus.repair.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    
    @Autowired
    private InventoryService inventoryService;
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventoryDTO> createInventory(@Valid @RequestBody InventoryDTO dto) {
        Inventory inventory = inventoryService.createInventory(dto);
        return ResponseEntity.ok(inventoryService.convertToDTO(inventory));
    }
    
    @GetMapping
    public ResponseEntity<List<InventoryDTO>> getAllInventories() {
        List<InventoryDTO> inventories = inventoryService.getAllInventories();
        return ResponseEntity.ok(inventories);
    }
    
    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAINTENANCE')")
    public ResponseEntity<List<InventoryDTO>> getLowStockItems() {
        List<Inventory> items = inventoryService.getLowStockItems();
        List<InventoryDTO> dtos = items.stream()
                .map(inventoryService::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<InventoryDTO> getInventoryById(@PathVariable Long id) {
        Inventory inventory = inventoryService.getInventoryById(id);
        return ResponseEntity.ok(inventoryService.convertToDTO(inventory));
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventoryDTO> updateInventory(@PathVariable Long id, @Valid @RequestBody InventoryDTO dto) {
        Inventory inventory = inventoryService.updateInventory(id, dto);
        return ResponseEntity.ok(inventoryService.convertToDTO(inventory));
    }
    
    @PutMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAINTENANCE')")
    public ResponseEntity<InventoryDTO> updateStock(
            @PathVariable Long id,
            @RequestParam Integer quantityChange) {
        Inventory inventory = inventoryService.updateStock(id, quantityChange);
        return ResponseEntity.ok(inventoryService.convertToDTO(inventory));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteInventory(@PathVariable Long id) {
        inventoryService.deleteInventory(id);
        return ResponseEntity.noContent().build();
    }
}
