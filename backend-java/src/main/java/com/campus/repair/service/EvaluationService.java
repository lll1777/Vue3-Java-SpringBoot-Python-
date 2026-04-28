package com.campus.repair.service;

import com.campus.repair.dto.EvaluationDTO;
import com.campus.repair.entity.Evaluation;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.User;
import com.campus.repair.repository.EvaluationRepository;
import com.campus.repair.repository.RepairOrderRepository;
import com.campus.repair.repository.StatusHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EvaluationService {
    
    @Autowired
    private EvaluationRepository evaluationRepository;
    
    @Autowired
    private RepairOrderRepository repairOrderRepository;
    
    @Autowired
    private StatusHistoryRepository statusHistoryRepository;
    
    @Autowired
    private UserService userService;
    
    @Transactional
    public Evaluation createEvaluation(EvaluationDTO dto) {
        RepairOrder order = repairOrderRepository.findById(dto.getRepairOrderId())
                .orElseThrow(() -> new RuntimeException("报修单不存在"));
        
        if (order.getStatus() != RepairOrder.OrderStatus.COMPLETED) {
            throw new RuntimeException("只有已完成的报修单才能评价");
        }
        
        if (evaluationRepository.findByRepairOrder(order).isPresent()) {
            throw new RuntimeException("该报修单已评价，不能重复评价");
        }
        
        User currentUser = userService.getCurrentUser();
        if (!order.getSubmitter().getId().equals(currentUser.getId())) {
            throw new RuntimeException("只有提交人才能评价");
        }
        
        Evaluation evaluation = new Evaluation();
        evaluation.setRepairOrder(order);
        evaluation.setEvaluator(currentUser);
        evaluation.setTechnician(order.getAssignedTo());
        evaluation.setRating(dto.getRating());
        evaluation.setComment(dto.getComment());
        evaluation.setOnTime(dto.getOnTime());
        evaluation.setProfessional(dto.getProfessional());
        evaluation.setFriendly(dto.getFriendly());
        
        Evaluation savedEvaluation = evaluationRepository.save(evaluation);
        
        order.setStatus(RepairOrder.OrderStatus.EVALUATED);
        repairOrderRepository.save(order);
        
        return savedEvaluation;
    }
    
    public Evaluation getEvaluationByOrderId(Long orderId) {
        return evaluationRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("评价不存在"));
    }
    
    public List<Evaluation> getMyEvaluations() {
        User currentUser = userService.getCurrentUser();
        return evaluationRepository.findByTechnician(currentUser);
    }
    
    public Double getTechnicianAverageRating(Long technicianId) {
        User technician = userService.getCurrentUser();
        if (technicianId != null) {
            technician = new User();
            technician.setId(technicianId);
        }
        return evaluationRepository.findAverageRatingByTechnician(technician);
    }
    
    public EvaluationDTO convertToDTO(Evaluation evaluation) {
        EvaluationDTO dto = new EvaluationDTO();
        dto.setId(evaluation.getId());
        dto.setRepairOrderId(evaluation.getRepairOrder().getId());
        dto.setRating(evaluation.getRating());
        dto.setComment(evaluation.getComment());
        dto.setOnTime(evaluation.getOnTime());
        dto.setProfessional(evaluation.getProfessional());
        dto.setFriendly(evaluation.getFriendly());
        return dto;
    }
}
