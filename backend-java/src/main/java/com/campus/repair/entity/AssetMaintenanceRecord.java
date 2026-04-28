package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "asset_maintenance_records")
@Data
public class AssetMaintenanceRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repair_order_id")
    private RepairOrder repairOrder;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MaintenanceType type;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MaintenanceResult result;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(columnDefinition = "TEXT")
    private String solution;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technician_id")
    private User technician;
    
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    
    private Double laborHours;
    
    @Column(columnDefinition = "TEXT")
    private String remark;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
    
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    public enum MaintenanceType {
        PREVENTIVE("预防性维护"),
        CORRECTIVE("修复性维护"),
        EMERGENCY("紧急维修"),
        ROUTINE("例行检查");
        
        private final String description;
        
        MaintenanceType(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    public enum MaintenanceResult {
        SUCCESS("维修成功"),
        PARTIAL("部分修复"),
        NEEDS_REPLACEMENT("需要更换"),
        REFERRED_TO_OTHERS("转其他部门"),
        SCRAPPED("已报废");
        
        private final String description;
        
        MaintenanceResult(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}
