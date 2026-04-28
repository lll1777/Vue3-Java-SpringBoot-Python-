package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "work_types")
@Data
public class WorkType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String code;
    
    @Column(nullable = false)
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(columnDefinition = "TEXT")
    private String keywords;
    
    private Integer sortOrder = 0;
    
    private Boolean enabled = true;
    
    @ManyToMany(mappedBy = "workTypes")
    private List<User> technicians = new ArrayList<>();
    
    @ManyToMany(mappedBy = "workTypes")
    private List<FaultCategory> faultCategories = new ArrayList<>();
    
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
    
    public enum WorkTypeCode {
        ELECTRICIAN("ELEC", "电工"),
        PLUMBER("PLUMB", "水暖工"),
        IT_TECHNICIAN("IT", "IT工程师"),
        CARPENTER("CARP", "木工"),
        HVAC_TECHNICIAN("HVAC", "空调维修"),
        LIFT_TECHNICIAN("LIFT", "电梯维修"),
        FIRE_TECHNICIAN("FIRE", "消防维修"),
        GENERAL_WORKER("GENERAL", "综合维修");
        
        private final String code;
        private final String name;
        
        WorkTypeCode(String code, String name) {
            this.code = code;
            this.name = name;
        }
        
        public String getCode() {
            return code;
        }
        
        public String getName() {
            return name;
        }
    }
}
