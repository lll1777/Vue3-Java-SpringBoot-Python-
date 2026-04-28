package com.campus.repair.repository;

import com.campus.repair.entity.TransferHistory;
import com.campus.repair.entity.RepairOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransferHistoryRepository extends JpaRepository<TransferHistory, Long> {
    List<TransferHistory> findByRepairOrderOrderByCreatedAt(RepairOrder repairOrder);
    List<TransferHistory> findByRepairOrderIdOrderByCreatedAt(Long repairOrderId);
}
