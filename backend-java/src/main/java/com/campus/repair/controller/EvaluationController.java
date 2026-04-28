package com.campus.repair.controller;

import com.campus.repair.dto.EvaluationDTO;
import com.campus.repair.entity.Evaluation;
import com.campus.repair.service.EvaluationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {
    
    @Autowired
    private EvaluationService evaluationService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<EvaluationDTO> createEvaluation(@Valid @RequestBody EvaluationDTO dto) {
        Evaluation evaluation = evaluationService.createEvaluation(dto);
        return ResponseEntity.ok(evaluationService.convertToDTO(evaluation));
    }
    
    @GetMapping("/order/{orderId}")
    public ResponseEntity<EvaluationDTO> getEvaluationByOrderId(@PathVariable Long orderId) {
        Evaluation evaluation = evaluationService.getEvaluationByOrderId(orderId);
        return ResponseEntity.ok(evaluationService.convertToDTO(evaluation));
    }
    
    @GetMapping("/my")
    @PreAuthorize("hasRole('MAINTENANCE') or hasRole('ADMIN')")
    public ResponseEntity<List<EvaluationDTO>> getMyEvaluations() {
        List<Evaluation> evaluations = evaluationService.getMyEvaluations();
        List<EvaluationDTO> dtos = evaluations.stream()
                .map(evaluationService::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    @GetMapping("/average-rating")
    @PreAuthorize("hasRole('MAINTENANCE') or hasRole('ADMIN')")
    public ResponseEntity<Double> getTechnicianAverageRating(
            @RequestParam(required = false) Long technicianId) {
        Double averageRating = evaluationService.getTechnicianAverageRating(technicianId);
        return ResponseEntity.ok(averageRating);
    }
}
