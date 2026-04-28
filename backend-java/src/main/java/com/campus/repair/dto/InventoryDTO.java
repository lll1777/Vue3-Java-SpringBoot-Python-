package com.campus.repair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InventoryDTO {
    private Long id;
    
    @NotBlank(message = "物品编码不能为空")
    private String itemCode;
    
    @NotBlank(message = "物品名称不能为空")
    private String name;
    
    private String category;
    private String unit;
    private String specifications;
    
    @NotNull(message = "数量不能为空")
    private Integer quantity;
    
    private Integer minStock;
    private Integer maxStock;
    private Double unitPrice;
    private String supplier;
    private String remarks;
}
