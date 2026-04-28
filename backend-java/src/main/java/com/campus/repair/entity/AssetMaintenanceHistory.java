package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "asset_maintenance_histories")
@Data
public class AssetMaintenanceHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repair_order_id")
    private RepairOrder repairOrder;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technician_id", nullable = false)
    private User technician;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MaintenanceType type;
    
    @Enumerated(EnumType.STRING)
    private Asset.AssetStatus fromStatus;
    
    @Enumerated(EnumType.STRING)
    private Asset.AssetStatus toStatus;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;
    
    @Column(columnDefinition = "TEXT")
    private String solution;
    
    private Double laborHours;
    
    private Double cost;
    
    private LocalDateTime startTime;
    
    private LocalDateTime endTime;
    
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    public enum MaintenanceType {
        REPAIR("维修"),
        PREVENTIVE("预防性维护"),
        INSPECTION("检查"),
        UPGRADE("升级"),
        REPLACEMENT("更换");
        
        private final String description;
        
        MaintenanceType(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}
