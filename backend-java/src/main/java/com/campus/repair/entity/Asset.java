package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "assets")
@Data
public class Asset {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String assetCode;
    
    @Column(nullable = false)
    private String name;
    
    private String category;
    private String model;
    private String serialNumber;
    
    private LocalDate purchaseDate;
    private Double purchasePrice;
    
    private String location;
    private String department;
    
    @Enumerated(EnumType.STRING)
    private AssetStatus status = AssetStatus.NORMAL;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsible_person_id")
    private User responsiblePerson;
    
    private String specifications;
    private String warrantyInfo;
    
    private LocalDateTime lastMaintenanceDate;
    private LocalDateTime nextMaintenanceDate;
    
    @Column(columnDefinition = "TEXT")
    private String remarks;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum AssetStatus {
        NORMAL("正常"),
        IN_MAINTENANCE("维修中"),
        FAULTY("故障"),
        SCRAPPED("报废");
        
        private final String description;
        
        AssetStatus(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}
