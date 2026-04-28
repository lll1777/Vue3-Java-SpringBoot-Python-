package com.campus.repair.repository;

import com.campus.repair.entity.WorkType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface WorkTypeRepository extends JpaRepository<WorkType, Long> {
    
    Optional<WorkType> findByCode(String code);
    
    Optional<WorkType> findByName(String name);
    
    List<WorkType> findByEnabledTrueOrderBySortOrderAsc();
    
    @Query("SELECT wt FROM WorkType wt JOIN wt.faultCategories fc WHERE fc.id = :faultCategoryId")
    List<WorkType> findByFaultCategoryId(@Param("faultCategoryId") Long faultCategoryId);
    
    @Query("SELECT wt FROM WorkType wt WHERE wt.code IN :codes")
    Set<WorkType> findByCodes(@Param("codes") Set<String> codes);
    
    @Query("SELECT wt FROM WorkType wt JOIN wt.technicians t WHERE t.id = :userId")
    List<WorkType> findByTechnicianId(@Param("userId") Long userId);
}
