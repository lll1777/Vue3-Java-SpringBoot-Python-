package com.campus.repair.service;

import com.campus.repair.dto.AssetDTO;
import com.campus.repair.entity.Asset;
import com.campus.repair.entity.User;
import com.campus.repair.repository.AssetRepository;
import com.campus.repair.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AssetService {
    
    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Transactional
    public Asset createAsset(AssetDTO dto) {
        if (assetRepository.findByAssetCode(dto.getAssetCode()).isPresent()) {
            throw new RuntimeException("资产编码已存在");
        }
        
        Asset asset = new Asset();
        asset.setAssetCode(dto.getAssetCode());
        asset.setName(dto.getName());
        asset.setCategory(dto.getCategory());
        asset.setModel(dto.getModel());
        asset.setSerialNumber(dto.getSerialNumber());
        asset.setPurchaseDate(dto.getPurchaseDate());
        asset.setPurchasePrice(dto.getPurchasePrice());
        asset.setLocation(dto.getLocation());
        asset.setDepartment(dto.getDepartment());
        asset.setSpecifications(dto.getSpecifications());
        asset.setWarrantyInfo(dto.getWarrantyInfo());
        asset.setRemarks(dto.getRemarks());
        
        if (dto.getStatus() != null) {
            asset.setStatus(Asset.AssetStatus.valueOf(dto.getStatus()));
        }
        
        if (dto.getResponsiblePersonId() != null) {
            User responsiblePerson = userRepository.findById(dto.getResponsiblePersonId())
                    .orElseThrow(() -> new RuntimeException("责任人不存在"));
            asset.setResponsiblePerson(responsiblePerson);
        }
        
        return assetRepository.save(asset);
    }
    
    public Asset getAssetById(Long id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("资产不存在"));
    }
    
    public List<AssetDTO> getAllAssets() {
        return assetRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public Asset updateAsset(Long id, AssetDTO dto) {
        Asset asset = assetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("资产不存在"));
        
        asset.setName(dto.getName());
        asset.setCategory(dto.getCategory());
        asset.setModel(dto.getModel());
        asset.setSerialNumber(dto.getSerialNumber());
        asset.setPurchaseDate(dto.getPurchaseDate());
        asset.setPurchasePrice(dto.getPurchasePrice());
        asset.setLocation(dto.getLocation());
        asset.setDepartment(dto.getDepartment());
        asset.setSpecifications(dto.getSpecifications());
        asset.setWarrantyInfo(dto.getWarrantyInfo());
        asset.setRemarks(dto.getRemarks());
        
        if (dto.getStatus() != null) {
            asset.setStatus(Asset.AssetStatus.valueOf(dto.getStatus()));
        }
        
        if (dto.getResponsiblePersonId() != null) {
            User responsiblePerson = userRepository.findById(dto.getResponsiblePersonId())
                    .orElseThrow(() -> new RuntimeException("责任人不存在"));
            asset.setResponsiblePerson(responsiblePerson);
        }
        
        return assetRepository.save(asset);
    }
    
    @Transactional
    public void deleteAsset(Long id) {
        Asset asset = assetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("资产不存在"));
        assetRepository.delete(asset);
    }
    
    public AssetDTO convertToDTO(Asset asset) {
        AssetDTO dto = new AssetDTO();
        dto.setId(asset.getId());
        dto.setAssetCode(asset.getAssetCode());
        dto.setName(asset.getName());
        dto.setCategory(asset.getCategory());
        dto.setModel(asset.getModel());
        dto.setSerialNumber(asset.getSerialNumber());
        dto.setPurchaseDate(asset.getPurchaseDate());
        dto.setPurchasePrice(asset.getPurchasePrice());
        dto.setLocation(asset.getLocation());
        dto.setDepartment(asset.getDepartment());
        dto.setStatus(asset.getStatus() != null ? asset.getStatus().name() : null);
        dto.setSpecifications(asset.getSpecifications());
        dto.setWarrantyInfo(asset.getWarrantyInfo());
        dto.setLastMaintenanceDate(asset.getLastMaintenanceDate());
        dto.setNextMaintenanceDate(asset.getNextMaintenanceDate());
        dto.setRemarks(asset.getRemarks());
        
        if (asset.getResponsiblePerson() != null) {
            dto.setResponsiblePersonId(asset.getResponsiblePerson().getId());
            dto.setResponsiblePersonName(asset.getResponsiblePerson().getRealName());
        }
        
        return dto;
    }
}
