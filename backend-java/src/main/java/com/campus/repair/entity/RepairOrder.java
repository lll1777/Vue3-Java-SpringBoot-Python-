package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "repair_orders")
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
    
    @Column(nullable = false)
    private String requiredSkillCode;
    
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
    
    @OneToMany(mappedBy = "repairOrder", cascade = CascadeType.ALL, orphanRemoval = false)
    private List<RepairMaterialUsage> materialUsages = new ArrayList<>();
    
    @Column(columnDefinition = "TEXT")
    private String solution;
    
    private String materialsUsed;
    private Double laborHours;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    @Version
    private Long version;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
        if (requiredSkillCode == null) {
            requiredSkillCode = determineRequiredSkillCode(faultCategory);
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public String determineRequiredSkillCode(String faultCategory) {
        if (faultCategory == null) {
            return Skill.SKILL_GENERAL;
        }
        
        String category = faultCategory.toLowerCase();
        
        if (category.contains("电气") || category.contains("电") || category.contains("灯") || category.contains("开关") || category.contains("插座")) {
            return Skill.SKILL_ELECTRIC;
        } else if (category.contains("水暖") || category.contains("水") || category.contains("马桶") || category.contains("水龙头") || category.contains("漏水")) {
            return Skill.SKILL_PLUMBING;
        } else if (category.contains("空调") || category.contains("通风") || category.contains("制冷") || category.contains("制热")) {
            return Skill.SKILL_HVAC;
        } else if (category.contains("IT") || category.contains("电脑") || category.contains("网络") || category.contains("打印机") || category.contains("投影")) {
            return Skill.SKILL_IT;
        } else if (category.contains("家具") || category.contains("门") || category.contains("锁") || category.contains("桌椅") || category.contains("窗")) {
            return Skill.SKILL_FURNITURE;
        } else if (category.contains("电梯") || category.contains("扶梯")) {
            return Skill.SKILL_LIFT;
        } else if (category.contains("消防")) {
            return Skill.SKILL_FIRE;
        }
        
        return Skill.SKILL_GENERAL;
    }
    
    public boolean canTransitionTo(OrderStatus newStatus) {
        return getValidNextStatuses().contains(newStatus);
    }
    
    public List<OrderStatus> getValidNextStatuses() {
        List<OrderStatus> validStatuses = new ArrayList<>();
        
        switch (status) {
            case PENDING:
                validStatuses.add(OrderStatus.ASSIGNED);
                validStatuses.add(OrderStatus.CANCELLED);
                break;
            case ASSIGNED:
                validStatuses.add(OrderStatus.IN_PROGRESS);
                validStatuses.add(OrderStatus.CANCELLED);
                break;
            case IN_PROGRESS:
                validStatuses.add(OrderStatus.COMPLETED);
                break;
            case COMPLETED:
                validStatuses.add(OrderStatus.EVALUATED);
                break;
            case EVALUATED:
                validStatuses.add(OrderStatus.CLOSED);
                break;
            default:
                break;
        }
        
        return validStatuses;
    }
    
    public boolean isInTerminalStatus() {
        return status == OrderStatus.CLOSED || status == OrderStatus.CANCELLED;
    }
    
    public boolean isAssignable() {
        return status == OrderStatus.PENDING;
    }
    
    public boolean isActive() {
        return status == OrderStatus.PENDING || 
               status == OrderStatus.ASSIGNED || 
               status == OrderStatus.IN_PROGRESS;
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
