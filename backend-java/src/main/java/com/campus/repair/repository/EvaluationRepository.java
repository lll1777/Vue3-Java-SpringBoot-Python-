package com.campus.repair.repository;

import com.campus.repair.entity.Evaluation;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    Optional<Evaluation> findByRepairOrder(RepairOrder repairOrder);
    Optional<Evaluation> findByRepairOrderId(Long repairOrderId);
    List<Evaluation> findByTechnician(User technician);
    
    @Query("SELECT AVG(e.rating) FROM Evaluation e WHERE e.technician = :technician")
    Double findAverageRatingByTechnician(@Param("technician") User technician);
    
    @Query("SELECT COUNT(e) FROM Evaluation e WHERE e.technician = :technician")
    long countByTechnician(@Param("technician") User technician);
}
