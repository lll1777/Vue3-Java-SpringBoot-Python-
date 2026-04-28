package com.campus.repair.repository;

import com.campus.repair.entity.RepairMaterial;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepairMaterialRepository extends JpaRepository<RepairMaterial, Long> {
    
    List<RepairMaterial> findByRepairOrder(RepairOrder repairOrder);
    
    List<RepairMaterial> findByRepairOrderId(Long repairOrderId);
    
    List<RepairMaterial> findByAsset(Asset asset);
    
    List<RepairMaterial> findByAssetId(Long assetId);
    
    @Query("SELECT rm FROM RepairMaterial rm WHERE rm.repairOrder.id = :orderId ORDER BY rm.createdAt")
    List<RepairMaterial> findByOrderIdOrdered(@Param("orderId") Long orderId);
    
    @Query("SELECT SUM(rm.quantity) FROM RepairMaterial rm WHERE rm.inventory.id = :inventoryId")
    Long sumQuantityByInventoryId(@Param("inventoryId") Long inventoryId);
    
    @Query("SELECT COUNT(rm) FROM RepairMaterial rm WHERE rm.repairOrder.id = :orderId")
    long countByRepairOrderId(@Param("orderId") Long orderId);
}
