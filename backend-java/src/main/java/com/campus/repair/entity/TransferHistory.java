package com.campus.repair.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "transfer_histories")
@Data
public class TransferHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repair_order_id", nullable = false)
    private RepairOrder repairOrder;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_technician_id", nullable = false)
    private User fromTechnician;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_technician_id", nullable = false)
    private User toTechnician;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id")
    private User operator;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;
    
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
