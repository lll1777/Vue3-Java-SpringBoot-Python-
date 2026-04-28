package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "repair_orders", indexes = {
    @Index(name = "idx_repair_order_status", columnList = "status"),
    @Index(name = "idx_repair_order_asset", columnList = "asset_id"),
    @Index(name = "idx_repair_order_room", columnList = "room_id"),
    @Index(name = "idx_repair_order_submitter", columnList = "submitter_id"),
    @Index(name = "idx_repair_order_assigned", columnList = "assigned_to")
})
@Data
public class RepairOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String orderNumber;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitter_id", nullable = false)
    private User submitter;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id")
    private Asset asset;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;
    
    @Column(nullable = false)
    private String title;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(nullable = false)
    private String faultCategory;
    
    @Deprecated
    private String location;
    private String contactInfo;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PENDING;
    
    @Enumerated(EnumType.STRING)
    private PriorityLevel priority = PriorityLevel.NORMAL;
    
    private String imageUrls;
    
    private LocalDateTime submittedAt;
    private LocalDateTime assignedAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime closedAt;
    
    private Integer urgencyCount = 0;
    private LocalDateTime lastUrgencyAt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_technician")
    private User previousTechnician;
    
    @OneToMany(mappedBy = "repairOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StatusHistory> statusHistories = new ArrayList<>();
    
    @OneToMany(mappedBy = "repairOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TransferHistory> transferHistories = new ArrayList<>();
    
    @OneToMany(mappedBy = "repairOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RepairMaterial> repairMaterials = new ArrayList<>();
    
    @Column(columnDefinition = "TEXT")
    private String solution;
    
    @Deprecated
    private String materialsUsed;
    private Double laborHours;
    
    @Version
    private Long version = 0L;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum OrderStatus {
        PENDING("待接单"),
        ASSIGNED("已派单"),
        IN_PROGRESS("维修中"),
        COMPLETED("已完成"),
        EVALUATED("已评价"),
        CLOSED("已关闭"),
        CANCELLED("已取消");
        
        private final String description;
        
        OrderStatus(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    public enum PriorityLevel {
        LOW("低"),
        NORMAL("普通"),
        HIGH("高"),
        URGENT("紧急");
        
        private final String description;
        
        PriorityLevel(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}
