package com.campus.repair.service;

import com.campus.repair.dto.InventoryDTO;
import com.campus.repair.entity.Inventory;
import com.campus.repair.repository.InventoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventoryService {
    
    @Autowired
    private InventoryRepository inventoryRepository;
    
    @Transactional
    public Inventory createInventory(InventoryDTO dto) {
        if (inventoryRepository.findByItemCode(dto.getItemCode()).isPresent()) {
            throw new RuntimeException("物品编码已存在");
        }
        
        Inventory inventory = new Inventory();
        inventory.setItemCode(dto.getItemCode());
        inventory.setName(dto.getName());
        inventory.setCategory(dto.getCategory());
        inventory.setUnit(dto.getUnit());
        inventory.setSpecifications(dto.getSpecifications());
        inventory.setQuantity(dto.getQuantity() != null ? dto.getQuantity() : 0);
        inventory.setMinStock(dto.getMinStock() != null ? dto.getMinStock() : 10);
        inventory.setMaxStock(dto.getMaxStock() != null ? dto.getMaxStock() : 100);
        inventory.setUnitPrice(dto.getUnitPrice());
        inventory.setSupplier(dto.getSupplier());
        inventory.setRemarks(dto.getRemarks());
        
        return inventoryRepository.save(inventory);
    }
    
    public Inventory getInventoryById(Long id) {
        return inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("库存物品不存在"));
    }
    
    public List<InventoryDTO> getAllInventories() {
        return inventoryRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<Inventory> getLowStockItems() {
        return inventoryRepository.findLowStockItems();
    }
    
    @Transactional
    public Inventory updateInventory(Long id, InventoryDTO dto) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("库存物品不存在"));
        
        inventory.setName(dto.getName());
        inventory.setCategory(dto.getCategory());
        inventory.setUnit(dto.getUnit());
        inventory.setSpecifications(dto.getSpecifications());
        if (dto.getQuantity() != null) {
            inventory.setQuantity(dto.getQuantity());
        }
        inventory.setMinStock(dto.getMinStock() != null ? dto.getMinStock() : inventory.getMinStock());
        inventory.setMaxStock(dto.getMaxStock() != null ? dto.getMaxStock() : inventory.getMaxStock());
        inventory.setUnitPrice(dto.getUnitPrice());
        inventory.setSupplier(dto.getSupplier());
        inventory.setRemarks(dto.getRemarks());
        
        return inventoryRepository.save(inventory);
    }
    
    @Transactional
    public Inventory updateStock(Long id, Integer quantityChange) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("库存物品不存在"));
        
        int newQuantity = inventory.getQuantity() + quantityChange;
        if (newQuantity < 0) {
            throw new RuntimeException("库存不足");
        }
        
        inventory.setQuantity(newQuantity);
        return inventoryRepository.save(inventory);
    }
    
    @Transactional
    public void deleteInventory(Long id) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("库存物品不存在"));
        inventoryRepository.delete(inventory);
    }
    
    public InventoryDTO convertToDTO(Inventory inventory) {
        InventoryDTO dto = new InventoryDTO();
        dto.setId(inventory.getId());
        dto.setItemCode(inventory.getItemCode());
        dto.setName(inventory.getName());
        dto.setCategory(inventory.getCategory());
        dto.setUnit(inventory.getUnit());
        dto.setSpecifications(inventory.getSpecifications());
        dto.setQuantity(inventory.getQuantity());
        dto.setMinStock(inventory.getMinStock());
        dto.setMaxStock(inventory.getMaxStock());
        dto.setUnitPrice(inventory.getUnitPrice());
        dto.setSupplier(inventory.getSupplier());
        dto.setRemarks(inventory.getRemarks());
        return dto;
    }
}
