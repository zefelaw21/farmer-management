package com.farmermanagement.asset.service;

import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetPhotoRequest;
import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetPhotoResponse;
import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetRequest;
import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetResponse;

import com.farmermanagement.asset.entity.OtherAsset;
import com.farmermanagement.asset.entity.OtherAssetPhoto;
import com.farmermanagement.asset.repository.OtherAssetPhotoRepository;
import com.farmermanagement.asset.repository.OtherAssetRepository;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.security.AccessScopeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OtherAssetService {

    private final OtherAssetRepository otherAssetRepository;
    private final OtherAssetPhotoRepository otherAssetPhotoRepository;
    private final CollateralAssetRepository collateralRepository;
    private final FarmerRegistrationService farmerService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;

    @Transactional
    public OtherAssetResponse addOtherAsset(UUID farmerId, OtherAssetRequest req) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        OtherAsset saved = otherAssetRepository.save(OtherAsset.builder()
                .farmer(farmer)
                .assetName(req.assetName())
                .category(req.category())
                .description(req.description())
                .quantity(req.quantity())
                .estimatedValue(req.estimatedValue())
                .condition(req.condition())
                .photoUrl(req.photoUrl())
                .build());
        return toOtherAssetResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OtherAssetResponse> listOtherAssets(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return otherAssetRepository.findByFarmerId(farmerId).stream()
                .filter(a -> !Boolean.TRUE.equals(a.getIsRemoved()))
                .map(this::toOtherAssetResponse)
                .toList();
    }

    @Transactional
    public OtherAssetResponse updateOtherAsset(UUID assetId, OtherAssetRequest req) {
        OtherAsset asset = requireActiveOtherAsset(assetId);
        scopeService.assertCanManageFarmer(asset.getFarmer());

        String oldSummary = asset.getAssetName() + " (Qty: " + asset.getQuantity() + ")";
        asset.setAssetName(req.assetName());
        asset.setCategory(req.category());
        asset.setDescription(req.description());
        asset.setQuantity(req.quantity());
        asset.setEstimatedValue(req.estimatedValue());
        asset.setCondition(req.condition());
        asset.setPhotoUrl(req.photoUrl());
        OtherAsset saved = otherAssetRepository.save(asset);

        historyService.record(asset.getFarmer(), "OTHER_ASSET", saved.getId(), saved.getAssetName(),
                "UPDATED", "Asset updated", null, oldSummary, saved.getAssetName() + " (Qty: " + saved.getQuantity() + ")");
        return toOtherAssetResponse(saved);
    }

    @Transactional
    public void removeOtherAsset(UUID assetId, RemoveWithReasonRequest req) {
        OtherAsset asset = requireActiveOtherAsset(assetId);
        scopeService.assertCanManageFarmer(asset.getFarmer());

        String eventType = req.eventType() != null && !req.eventType().isBlank() ? req.eventType().trim().toUpperCase() : "REMOVED";
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        String oldSummary = asset.getAssetName() + " (Qty: " + asset.getQuantity() + ")";

        historyService.archiveLinkedCollateralIfUnlocked(
                collateralRepository.findByOtherAssetId(assetId), eventType, req.reason(), eventDate);

        asset.setIsRemoved(true);
        asset.setRemovalReason(req.reason());
        asset.setRemovedAt(LocalDateTime.now());
        otherAssetRepository.save(asset);

        historyService.record(asset.getFarmer(), "OTHER_ASSET", asset.getId(), asset.getAssetName(),
                eventType, req.reason(), eventDate, oldSummary, "Removed (" + eventType + ")");
    }

    @Transactional
    public OtherAssetPhotoResponse addOtherAssetPhoto(UUID otherAssetId, OtherAssetPhotoRequest req) {
        OtherAsset asset = requireActiveOtherAsset(otherAssetId);
        scopeService.assertCanManageFarmer(asset.getFarmer());
        OtherAssetPhoto saved = otherAssetPhotoRepository.save(OtherAssetPhoto.builder()
                .otherAsset(asset)
                .photoPath(req.photoPath())
                .build());
        return new OtherAssetPhotoResponse(saved.getId(), otherAssetId, saved.getPhotoPath(), saved.getUploadedAt());
    }

    @Transactional(readOnly = true)
    public List<OtherAssetPhotoResponse> listOtherAssetPhotos(UUID otherAssetId) {
        OtherAsset asset = requireOtherAsset(otherAssetId);
        if (asset.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(asset.getFarmer());
        return otherAssetPhotoRepository.findByOtherAssetId(otherAssetId).stream()
                .map(p -> new OtherAssetPhotoResponse(p.getId(), otherAssetId, p.getPhotoPath(), p.getUploadedAt()))
                .toList();
    }

    private OtherAsset requireActiveOtherAsset(UUID id) {
        OtherAsset asset = requireOtherAsset(id);
        if (asset.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot modify asset of a deleted farmer");
        }
        if (Boolean.TRUE.equals(asset.getIsRemoved())) {
            throw new BusinessRuleException("Asset has already been removed");
        }
        return asset;
    }

    public OtherAsset requireOtherAsset(UUID id) {
        return otherAssetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Other asset not found: " + id));
    }

    private OtherAssetResponse toOtherAssetResponse(OtherAsset a) {
        return new OtherAssetResponse(a.getId(), a.getFarmer().getId(), a.getAssetName(), a.getCategory(),
                a.getDescription(), a.getQuantity(), a.getEstimatedValue(), a.getCondition(),
                a.getPhotoUrl(), a.getRegisteredAt());
    }
}
