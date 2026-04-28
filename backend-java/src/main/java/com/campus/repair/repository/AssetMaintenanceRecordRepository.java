package com.campus.repair.repository;

import com.campus.repair.entity.AssetMaintenanceRecord;
import com.campus.repair.entity.Asset;
import com.campus.repair.entity.RepairOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AssetMaintenanceRecordRepository extends JpaRepository<AssetMaintenanceRecord, Long> {
    
    List<AssetMaintenanceRecord> findByAsset(Asset asset);
    
    List<AssetMaintenanceRecord> findByAssetId(Long assetId);
    
    List<AssetMaintenanceRecord> findByRepairOrder(RepairOrder repairOrder);
    
    List<AssetMaintenanceRecord> findByRepairOrderId(Long repairOrderId);
    
    @Query("SELECT amr FROM AssetMaintenanceRecord amr WHERE amr.asset.id = :assetId ORDER BY amr.createdAt DESC")
    List<AssetMaintenanceRecord> findByAssetIdOrderByCreatedAtDesc(@Param("assetId") Long assetId);
    
    @Query("SELECT amr FROM AssetMaintenanceRecord amr WHERE amr.asset.id = :assetId AND amr.createdAt BETWEEN :start AND :end")
    List<AssetMaintenanceRecord> findByAssetIdAndCreatedAtBetween(
        @Param("assetId") Long assetId,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end
    );
    
    @Query("SELECT COUNT(amr) FROM AssetMaintenanceRecord amr WHERE amr.asset.id = :assetId")
    long countByAssetId(@Param("assetId") Long assetId);
    
    @Query("SELECT COUNT(amr) FROM AssetMaintenanceRecord amr WHERE amr.asset.id = :assetId AND amr.result = 'NEEDS_REPLACEMENT'")
    long countReplacementNeededByAssetId(@Param("assetId") Long assetId);
    
    @Query("SELECT AVG(amr.laborHours) FROM AssetMaintenanceRecord amr WHERE amr.asset.id = :assetId")
    Double findAverageLaborHoursByAssetId(@Param("assetId") Long assetId);
}
