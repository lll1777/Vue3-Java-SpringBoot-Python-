package com.campus.repair.controller;

import com.campus.repair.entity.FaultCategory;
import com.campus.repair.service.FaultCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/fault-categories")
public class FaultCategoryController {
    
    @Autowired
    private FaultCategoryService faultCategoryService;
    
    @GetMapping("/enabled")
    public ResponseEntity<List<FaultCategory>> getAllEnabledCategories() {
        List<FaultCategory> categories = faultCategoryService.getAllEnabledCategories();
        return ResponseEntity.ok(categories);
    }
    
    @GetMapping("/top")
    public ResponseEntity<List<FaultCategory>> getTopCategories() {
        List<FaultCategory> categories = faultCategoryService.getTopCategories();
        return ResponseEntity.ok(categories);
    }
    
    @GetMapping("/recommend")
    public ResponseEntity<List<FaultCategory>> recommendCategories(@RequestParam String keyword) {
        List<FaultCategory> categories = faultCategoryService.recommendCategories(keyword);
        return ResponseEntity.ok(categories);
    }
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FaultCategory> createCategory(@RequestBody FaultCategory category) {
        FaultCategory created = faultCategoryService.createCategory(category);
        return ResponseEntity.ok(created);
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FaultCategory> updateCategory(@PathVariable Long id, @RequestBody FaultCategory category) {
        FaultCategory updated = faultCategoryService.updateCategory(id, category);
        return ResponseEntity.ok(updated);
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        faultCategoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }
}
