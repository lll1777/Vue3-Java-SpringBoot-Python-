package com.campus.repair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RepairOrderDTO {
    private Long id;
    private String orderNumber;
    
    private Long submitterId;
    private String submitterName;
    
    private Long assignedToId;
    private String assignedToName;
    
    private Long assetId;
    private String assetName;
    
    @NotBlank(message = "标题不能为空")
    private String title;
    
    private String description;
    
    @NotBlank(message = "故障分类不能为空")
    private String faultCategory;
    
    private String location;
    private String contactInfo;
    private String status;
    private String priority;
    private String imageUrls;
    
    private LocalDateTime submittedAt;
    private LocalDateTime assignedAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    
    private Integer urgencyCount;
    private String solution;
    private String materialsUsed;
    private Double laborHours;
}
