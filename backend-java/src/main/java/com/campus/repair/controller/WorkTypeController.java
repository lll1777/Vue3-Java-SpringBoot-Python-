package com.campus.repair.controller;

import com.campus.repair.entity.WorkType;
import com.campus.repair.repository.WorkTypeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/work-types")
@CrossOrigin
public class WorkTypeController {
    
    @Autowired
    private WorkTypeRepository workTypeRepository;
    
    @GetMapping
    public ResponseEntity<List<WorkType>> getAll() {
        return ResponseEntity.ok(workTypeRepository.findAll());
    }
    
    @GetMapping("/enabled")
    public ResponseEntity<List<WorkType>> getEnabled() {
        List<WorkType> workTypes = workTypeRepository.findByEnabledTrueOrderBySortOrderAsc();
        return ResponseEntity.ok(workTypes);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<WorkType> getById(@PathVariable Long id) {
        return workTypeRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/code/{code}")
    public ResponseEntity<WorkType> getByCode(@PathVariable String code) {
        return workTypeRepository.findByCode(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/technician/{technicianId}")
    public ResponseEntity<List<WorkType>> getByTechnician(@PathVariable Long technicianId) {
        List<WorkType> workTypes = workTypeRepository.findByTechnicianId(technicianId);
        return ResponseEntity.ok(workTypes);
    }
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkType> create(@RequestBody WorkType workType) {
        Optional<WorkType> existing = workTypeRepository.findByCode(workType.getCode());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("该工种代码已存在");
        }
        
        WorkType saved = workTypeRepository.save(workType);
        return ResponseEntity.ok(saved);
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkType> update(@PathVariable Long id, @RequestBody WorkType workTypeDetails) {
        return workTypeRepository.findById(id)
                .map(workType -> {
                    workType.setCode(workTypeDetails.getCode());
                    workType.setName(workTypeDetails.getName());
                    workType.setDescription(workTypeDetails.getDescription());
                    workType.setKeywords(workTypeDetails.getKeywords());
                    workType.setSortOrder(workTypeDetails.getSortOrder());
                    workType.setEnabled(workTypeDetails.getEnabled());
                    return ResponseEntity.ok(workTypeRepository.save(workType));
                })
                .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return workTypeRepository.findById(id)
                .map(workType -> {
                    workTypeRepository.delete(workType);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
