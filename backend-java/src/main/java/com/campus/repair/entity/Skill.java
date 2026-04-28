package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "skills")
@Data
public class Skill {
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
    private String faultCategories;
    
    private Integer sortOrder = 0;
    
    private Boolean enabled = true;
    
    @ManyToMany(mappedBy = "skills", fetch = FetchType.LAZY)
    private Set<User> technicians = new HashSet<>();
    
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
    
    public static final String SKILL_ELECTRIC = "ELECTRIC";
    public static final String SKILL_PLUMBING = "PLUMBING";
    public static final String SKILL_IT = "IT";
    public static final String SKILL_HVAC = "HVAC";
    public static final String SKILL_FURNITURE = "FURNITURE";
    public static final String SKILL_LIFT = "LIFT";
    public static final String SKILL_FIRE = "FIRE";
    public static final String SKILL_GENERAL = "GENERAL";
}
