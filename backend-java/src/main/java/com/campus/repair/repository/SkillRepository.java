package com.campus.repair.repository;

import com.campus.repair.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByCode(String code);
    
    Optional<Skill> findByName(String name);
    
    List<Skill> findByEnabledTrueOrderBySortOrderAsc();
    
    @Query("SELECT s FROM Skill s WHERE s.faultCategories LIKE %:category% AND s.enabled = true")
    List<Skill> findByFaultCategory(@Param("category") String category);
    
    @Query("SELECT s FROM Skill s JOIN s.technicians t WHERE t.id = :technicianId AND s.enabled = true")
    List<Skill> findByTechnicianId(@Param("technicianId") Long technicianId);
    
    @Query("SELECT s.code FROM Skill s WHERE s.enabled = true")
    List<String> findAllEnabledCodes();
}
