package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "fault_categories")
@Data
public class FaultCategory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String code;
    
    @Column(nullable = false)
    private String name;
    
    private String parentCode;
    private Integer sortOrder = 0;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(columnDefinition = "TEXT")
    private String keywords;
    
    private Boolean enabled = true;
    
    private Integer usageCount = 0;
    
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "fault_category_work_types",
        joinColumns = @JoinColumn(name = "fault_category_id"),
        inverseJoinColumns = @JoinColumn(name = "work_type_id")
    )
    private Set<WorkType> workTypes = new HashSet<>();
    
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
}
