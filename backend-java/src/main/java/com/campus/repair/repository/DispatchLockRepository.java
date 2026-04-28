package com.campus.repair.repository;

import com.campus.repair.entity.DispatchLock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DispatchLockRepository extends JpaRepository<DispatchLock, Long> {
    Optional<DispatchLock> findByRepairOrderIdAndLockKey(Long repairOrderId, String lockKey);
    
    Optional<DispatchLock> findByRepairOrderIdAndReleasedFalse(Long repairOrderId);
    
    List<DispatchLock> findByRepairOrderId(Long repairOrderId);
    
    @Query("SELECT l FROM DispatchLock l WHERE l.repairOrderId = :repairOrderId AND l.released = false AND (l.expiredAt IS NULL OR l.expiredAt > :now)")
    Optional<DispatchLock> findActiveLockByRepairOrderId(
            @Param("repairOrderId") Long repairOrderId,
            @Param("now") LocalDateTime now
    );
    
    @Modifying
    @Query("UPDATE DispatchLock l SET l.released = true, l.releasedAt = :now WHERE l.repairOrderId = :repairOrderId AND l.released = false")
    int releaseAllLocksForOrder(@Param("repairOrderId") Long repairOrderId, @Param("now") LocalDateTime now);
    
    @Modifying
    @Query("DELETE FROM DispatchLock l WHERE l.expiredAt < :now")
    int deleteExpiredLocks(@Param("now") LocalDateTime now);
    
    boolean existsByRepairOrderIdAndReleasedFalse(Long repairOrderId);
}
