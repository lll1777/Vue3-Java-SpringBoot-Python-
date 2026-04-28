package com.campus.repair.repository;

import com.campus.repair.entity.AssetMaintenanceHistory;
import com.campus.repair.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AssetMaintenanceHistoryRepository extends JpaRepository<AssetMaintenanceHistory, Long> {
    List<AssetMaintenanceHistory> findByAsset(Asset asset);
    
    List<AssetMaintenanceHistory> findByAssetId(Long assetId);
    
    List<AssetMaintenanceHistory> findByAssetIdOrderByCreatedAtDesc(Long assetId);
    
    @Query("SELECT h FROM AssetMaintenanceHistory h WHERE h.asset.id = :assetId AND h.createdAt BETWEEN :start AND :end ORDER BY h.createdAt DESC")
    List<AssetMaintenanceHistory> findByAssetIdAndDateRange(
            @Param("assetId") Long assetId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
    
    @Query("SELECT COUNT(h) FROM AssetMaintenanceHistory h WHERE h.asset.id = :assetId AND h.type = 'REPAIR'")
    long countRepairsByAssetId(@Param("assetId") Long assetId);
    
    @Query("SELECT SUM(h.laborHours) FROM AssetMaintenanceHistory h WHERE h.asset.id = :assetId")
    Double sumLaborHoursByAssetId(@Param("assetId") Long assetId);
    
    @Query("SELECT SUM(h.cost) FROM AssetMaintenanceHistory h WHERE h.asset.id = :assetId")
    Double sumCostByAssetId(@Param("assetId") Long assetId);
}
