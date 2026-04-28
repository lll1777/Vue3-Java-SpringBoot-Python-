package com.campus.repair.service;

import com.campus.repair.entity.FaultCategory;
import com.campus.repair.repository.FaultCategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FaultCategoryService {
    
    @Autowired
    private FaultCategoryRepository faultCategoryRepository;
    
    public List<FaultCategory> getAllEnabledCategories() {
        return faultCategoryRepository.findByEnabledTrueOrderBySortOrderAsc();
    }
    
    public List<FaultCategory> getTopCategories() {
        return faultCategoryRepository.findTopCategories();
    }
    
    public List<FaultCategory> recommendCategories(String keyword) {
        return faultCategoryRepository.findByKeywordsContaining(keyword);
    }
    
    @Transactional
    public FaultCategory createCategory(FaultCategory category) {
        if (faultCategoryRepository.findByCode(category.getCode()).isPresent()) {
            throw new RuntimeException("分类编码已存在");
        }
        return faultCategoryRepository.save(category);
    }
    
    @Transactional
    public FaultCategory updateCategory(Long id, FaultCategory category) {
        FaultCategory existing = faultCategoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("分类不存在"));
        
        existing.setName(category.getName());
        existing.setDescription(category.getDescription());
        existing.setKeywords(category.getKeywords());
        existing.setSortOrder(category.getSortOrder());
        existing.setEnabled(category.getEnabled());
        
        return faultCategoryRepository.save(existing);
    }
    
    @Transactional
    public void deleteCategory(Long id) {
        FaultCategory category = faultCategoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("分类不存在"));
        faultCategoryRepository.delete(category);
    }
}
