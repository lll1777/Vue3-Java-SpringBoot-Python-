package com.campus.repair.repository;

import com.campus.repair.entity.RepairMaterialUsage;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepairMaterialUsageRepository extends JpaRepository<RepairMaterialUsage, Long> {
    List<RepairMaterialUsage> findByRepairOrder(RepairOrder repairOrder);
    
    List<RepairMaterialUsage> findByRepairOrderId(Long repairOrderId);
    
    List<RepairMaterialUsage> findByAsset(Asset asset);
    
    List<RepairMaterialUsage> findByAssetId(Long assetId);
    
    @Query("SELECT SUM(u.quantity) FROM RepairMaterialUsage u WHERE u.asset.id = :assetId")
    Long sumQuantityByAssetId(@Param("assetId") Long assetId);
    
    @Query("SELECT SUM(u.totalPrice) FROM RepairMaterialUsage u WHERE u.asset.id = :assetId")
    Double sumTotalPriceByAssetId(@Param("assetId") Long assetId);
}
