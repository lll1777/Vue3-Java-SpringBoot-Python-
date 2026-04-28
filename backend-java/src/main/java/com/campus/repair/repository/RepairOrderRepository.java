package com.campus.repair.repository;

import com.campus.repair.entity.Asset;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.Room;
import com.campus.repair.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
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
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RepairOrder r WHERE r.id = :id")
    Optional<RepairOrder> findByIdWithLock(@Param("id") Long id);
    
    @Query("SELECT r FROM RepairOrder r WHERE r.asset = :asset AND r.status IN :activeStatuses")
    List<RepairOrder> findActiveOrdersByAsset(
        @Param("asset") Asset asset,
        @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT COUNT(r) FROM RepairOrder r WHERE r.asset = :asset AND r.status IN :activeStatuses")
    long countActiveOrdersByAsset(
        @Param("asset") Asset asset,
        @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT r FROM RepairOrder r WHERE r.room = :room AND r.status IN :activeStatuses")
    List<RepairOrder> findActiveOrdersByRoom(
        @Param("room") Room room,
        @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Query("SELECT r FROM RepairOrder r WHERE r.assignedTo = :technician AND r.status IN :statuses")
    List<RepairOrder> findByAssignedToAndStatusIn(
        @Param("technician") User technician,
        @Param("statuses") List<RepairOrder.OrderStatus> statuses
    );
    
    @Query("SELECT COUNT(r) FROM RepairOrder r WHERE r.assignedTo = :technician AND r.status IN :statuses")
    long countByAssignedToAndStatusIn(
        @Param("technician") User technician,
        @Param("statuses") List<RepairOrder.OrderStatus> statuses
    );
    
    @Query("SELECT r FROM RepairOrder r WHERE r.id = :id AND r.version = :version")
    Optional<RepairOrder> findByIdAndVersion(@Param("id") Long id, @Param("version") Long version);
    
    @Query("SELECT r FROM RepairOrder r WHERE r.asset.id = :assetId AND r.status IN :activeStatuses")
    List<RepairOrder> findActiveOrdersByAssetId(
        @Param("assetId") Long assetId,
        @Param("activeStatuses") List<RepairOrder.OrderStatus> activeStatuses
    );
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RepairOrder r WHERE r.status = 'PENDING' AND r.assignedTo IS NULL ORDER BY r.priority DESC, r.createdAt ASC")
    @QueryHints({
        @QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")
    })
    List<RepairOrder> findPendingOrdersForAssignmentWithLock();
}
