package com.campus.repair.repository;

import com.campus.repair.entity.FaultCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FaultCategoryRepository extends JpaRepository<FaultCategory, Long> {
    Optional<FaultCategory> findByCode(String code);
    Optional<FaultCategory> findByName(String name);
    List<FaultCategory> findByParentCode(String parentCode);
    List<FaultCategory> findByEnabledTrueOrderBySortOrderAsc();
    
    @Query("SELECT f FROM FaultCategory f WHERE f.enabled = true ORDER BY f.usageCount DESC")
    List<FaultCategory> findTopCategories();
    
    @Query("SELECT f FROM FaultCategory f WHERE f.keywords LIKE %:keyword% AND f.enabled = true")
    List<FaultCategory> findByKeywordsContaining(@Param("keyword") String keyword);
}
