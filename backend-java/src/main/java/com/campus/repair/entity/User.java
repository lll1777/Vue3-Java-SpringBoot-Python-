package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String username;
    
    @Column(nullable = false)
    private String password;
    
    @Column(nullable = false)
    private String realName;
    
    private String phone;
    private String email;
    private String department;
    
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
    
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_skills",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> skills = new HashSet<>();
    
    @Column(nullable = false)
    private Boolean enabled = true;
    
    private Integer maxWorkload = 10;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    @Version
    private Long version;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (maxWorkload == null) {
            maxWorkload = 10;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public boolean hasSkill(String skillCode) {
        if (skills == null || skills.isEmpty()) {
            return false;
        }
        return skills.stream().anyMatch(s -> s.getCode().equals(skillCode));
    }
    
    public boolean hasAnySkill(Set<String> skillCodes) {
        if (skillCodes == null || skillCodes.isEmpty()) {
            return true;
        }
        if (skills == null || skills.isEmpty()) {
            return false;
        }
        return skills.stream().anyMatch(s -> skillCodes.contains(s.getCode()));
    }
}
