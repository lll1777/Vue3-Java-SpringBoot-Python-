package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "dispatch_locks", 
       uniqueConstraints = {
           @UniqueConstraint(columnNames = {"repairOrderId", "lockKey"})
       })
@Data
public class DispatchLock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long repairOrderId;
    
    @Column(nullable = false, length = 100)
    private String lockKey;
    
    @Column(nullable = false)
    private Long technicianId;
    
    @Column(nullable = false)
    private LocalDateTime acquiredAt;
    
    private LocalDateTime expiredAt;
    
    @Column(nullable = false)
    private Boolean released = false;
    
    private LocalDateTime releasedAt;
    
    @Version
    private Long version;
    
    public boolean isExpired() {
        if (expiredAt == null) {
            return false;
        }
        return LocalDateTime.now().isAfter(expiredAt);
    }
    
    public boolean isActive() {
        return !released && !isExpired();
    }
}
