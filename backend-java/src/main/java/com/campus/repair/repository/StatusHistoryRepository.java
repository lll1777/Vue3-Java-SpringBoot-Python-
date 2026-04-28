package com.campus.repair.repository;

import com.campus.repair.entity.StatusHistory;
import com.campus.repair.entity.RepairOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
    List<StatusHistory> findByRepairOrderOrderByCreatedAt(RepairOrder repairOrder);
    List<StatusHistory> findByRepairOrderIdOrderByCreatedAt(Long repairOrderId);
}
