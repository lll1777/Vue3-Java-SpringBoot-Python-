package com.campus.repair.repository;

import com.campus.repair.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findByItemCode(String itemCode);
    
    @Query("SELECT i FROM Inventory i WHERE i.quantity <= i.minStock")
    List<Inventory> findLowStockItems();
    
    List<Inventory> findByCategory(String category);
    
    @Query("SELECT i.category, SUM(i.quantity) FROM Inventory i GROUP BY i.category")
    List<Object[]> countByCategory();
}
