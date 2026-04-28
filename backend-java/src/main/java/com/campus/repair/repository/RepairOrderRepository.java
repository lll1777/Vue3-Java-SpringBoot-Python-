package com.campus.repair.repository;

import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.User;
import com.campus.repair.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {
    Optional<RepairOrder> findByOrderNumber(String orderNumber);
    
    List<RepairOrder> findBySubmitter(User submitter);
    List<RepairOrder> findByAssignedTo(User assignedTo);
    
    List<RepairOrder> findByStatus(RepairOrder.OrderStatus status);
    
    @Query("SELECT r FROM RepairOrder r WHERE r.submitter = :submitter ORDER BY r.createdAt DESC")
    List<RepairOrder> findBySubmitterOrderByCreatedAtDesc(@Param("submitter") User submitter);
    
    @Query("SELECT r FROM RepairOrder r WHERE r.assignedTo = :technician ORDER BY r.createdAt DESC")
    List<RepairOrder> findByAssignedToOrderByCreatedAtDesc(@Param("technician") User technician);
    
    @Query("SELECT COUNT(r) FROM RepairOrder r WHERE r.status = :status")
    long countByStatus(@Param("status") RepairOrder.OrderStatus status);
    
    @Query("SELECT COUNT(r) FROM RepairOrder r WHERE r.createdAt BETWEEN :start AND :end")
    long countByCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT r.faultCategory, COUNT(r) FROM RepairOrder r GROUP BY r.faultCategory ORDER BY COUNT(r) DESC")
    List<Object[]> countByFaultCategory();
    
    @Query("SELECT r FROM RepairOrder r WHERE r.status = :status AND r.assignedTo IS NULL")
    List<RepairOrder> findPendingOrdersWithoutAssignee(@Param("status") RepairOrder.OrderStatus status);
    
    @Query("SELECT r FROM RepairOrder r WHERE r.asset = :asset AND r.status IN :activeStatuses")
    List<RepairOrder> findActiveOrdersByAsset(
            @Param("asset") Asset asset,
            @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT r FROM RepairOrder r WHERE r.asset.id = :assetId AND r.status IN :activeStatuses")
    List<RepairOrder> findActiveOrdersByAssetId(
            @Param("assetId") Long assetId,
            @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT COUNT(r) FROM RepairOrder r WHERE r.asset.id = :assetId AND r.status IN :activeStatuses")
    long countActiveOrdersByAssetId(
            @Param("assetId") Long assetId,
            @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT COUNT(r) FROM RepairOrder r WHERE r.assignedTo.id = :technicianId AND r.status IN :activeStatuses")
    long countActiveOrdersByTechnicianId(
            @Param("technicianId") Long technicianId,
            @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT r FROM RepairOrder r WHERE r.requiredSkillCode = :skillCode AND r.status = :status AND r.assignedTo IS NULL")
    List<RepairOrder> findPendingOrdersBySkill(
            @Param("skillCode") String skillCode,
            @Param("status") RepairOrder.OrderStatus status
    );
    
    @Query("SELECT r FROM RepairOrder r WHERE r.status IN :statuses ORDER BY " +
           "CASE r.priority " +
           "  WHEN 'URGENT' THEN 1 " +
           "  WHEN 'HIGH' THEN 2 " +
           "  WHEN 'NORMAL' THEN 3 " +
           "  WHEN 'LOW' THEN 4 " +
           "END ASC, r.createdAt ASC")
    List<RepairOrder> findByStatusesOrderByPriorityAndCreatedAt(
            @Param("statuses") List<RepairOrder.OrderStatus> statuses
    );
}
