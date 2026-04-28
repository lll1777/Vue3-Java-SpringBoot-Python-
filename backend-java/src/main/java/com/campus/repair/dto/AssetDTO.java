package com.campus.repair.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AssetDTO {
    private Long id;
    
    @NotBlank(message = "资产编码不能为空")
    private String assetCode;
    
    @NotBlank(message = "资产名称不能为空")
    private String name;
    
    private String category;
    private String model;
    private String serialNumber;
    private LocalDate purchaseDate;
    private Double purchasePrice;
    private String location;
    private String department;
    private String status;
    private Long responsiblePersonId;
    private String responsiblePersonName;
    private String specifications;
    private String warrantyInfo;
    private LocalDateTime lastMaintenanceDate;
    private LocalDateTime nextMaintenanceDate;
    private String remarks;
}
