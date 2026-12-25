package com.farmermanagement.collateral.service;

import com.farmermanagement.asset.entity.OtherAsset;
import com.farmermanagement.asset.repository.OtherAssetRepository;
import com.farmermanagement.asset.service.OtherAssetService;
import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.beekeeping.repository.BeehiveRepository;
import com.farmermanagement.beekeeping.service.BeekeepingService;
import com.farmermanagement.collateral.dto.CollateralDtos.*;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralAssetType;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.entity.CollateralValueHistory;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.collateral.repository.CollateralValueHistoryRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerHouse;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.land.repository.LandPlotRepository;
import com.farmermanagement.land.service.LandService;
import com.farmermanagement.livestock.entity.Livestock;
import com.farmermanagement.livestock.repository.LivestockRepository;
import com.farmermanagement.livestock.service.LivestockService;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CollateralService {

    private final CollateralAssetRepository collateralRepository;
    private final CollateralValueHistoryRepository historyRepository;
    private final FarmerRegistrationService farmerService;
    private final LandService landService;
    private final LivestockService livestockService;
    private final BeekeepingService beekeepingService;
    private final OtherAssetService otherAssetService;
    private final LandPlotRepository landPlotRepository;
    private final LivestockRepository livestockRepository;
    private final BeehiveRepository beehiveRepository;
    private final FarmerHouseRepository farmerHouseRepository;
    private final OtherAssetRepository otherAssetRepository;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public CollateralAssetResponse register(UUID farmerId, RegisterCollateralRequest req) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);

        CollateralAsset saved = upsertCollateralForAsset(
                farmer,
                req.assetType(),
                req.assetId(),
                req.estimatedValue(),
                req.currentValue() != null ? req.currentValue() : req.estimatedValue(),
                req.photoUrl(),
                true
        );
        auditService.log("CREATE", "collateral_assets", saved.getId(), null,
                Map.of("assetType", saved.getAssetType().name(), "status", saved.getStatus().name()));
        return toResponse(saved);
    }

    @Transactional
    public CollateralAsset ensureRegisteredForLoan(UUID farmerId,
                                                   CollateralAssetType assetType,
                                                   UUID sourceAssetId,
                                                   BigDecimal fallbackValue) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        return upsertCollateralForAsset(
                farmer,
                assetType,
                sourceAssetId,
                fallbackValue,
                fallbackValue,
                null,
                false
        );
    }

    private CollateralAsset upsertCollateralForAsset(Farmer farmer,
                                                     CollateralAssetType assetType,
                                                     UUID sourceAssetId,
                                                     BigDecimal estimatedValue,
                                                     BigDecimal currentValue,
                                                     String photoUrl,
                                                     boolean failIfAlreadyActive) {
        UUID farmerId = farmer.getId();
        BigDecimal resolvedEstimated = estimatedValue;
        BigDecimal resolvedCurrent = currentValue != null ? currentValue : estimatedValue;
        String resolvedPhoto = photoUrl;

        CollateralAsset.CollateralAssetBuilder builder = CollateralAsset.builder()
                .farmer(farmer)
                .assetType(assetType)
                .status(CollateralStatus.FREE);

        Optional<CollateralAsset> existingLink = Optional.empty();
        switch (assetType) {
            case LAND -> {
                LandPlot plot = landService.requireLandPlot(sourceAssetId);
                if (!plot.getFarmer().getId().equals(farmerId) || Boolean.TRUE.equals(plot.getIsRemoved())) {
                    throw new BusinessRuleException("Active land plot does not belong to farmer");
                }
                existingLink = collateralRepository.findByLandPlotIdForUpdate(sourceAssetId)
                        .or(() -> collateralRepository.findByLandPlotId(sourceAssetId));
                if (resolvedPhoto == null) resolvedPhoto = plot.getPhotoUrl();
                builder.landPlot(plot);
            }
            case LIVESTOCK -> {
                Livestock ls = livestockService.requireLivestock(sourceAssetId);
                if (!ls.getFarmer().getId().equals(farmerId) || Boolean.TRUE.equals(ls.getIsRemoved())) {
                    throw new BusinessRuleException("Active livestock does not belong to farmer");
                }
                existingLink = collateralRepository.findByLivestockIdForUpdate(sourceAssetId)
                        .or(() -> collateralRepository.findByLivestockId(sourceAssetId));
                BigDecimal derived = deriveLivestockValue(ls);
                if (resolvedEstimated == null) resolvedEstimated = derived;
                if (resolvedCurrent == null) resolvedCurrent = derived;
                if (resolvedPhoto == null) resolvedPhoto = ls.getPhotoUrl();
                builder.livestock(ls);
            }
            case BEEHIVE -> {
                Beehive bh = beekeepingService.requireBeehive(sourceAssetId);
                if (!bh.getFarmer().getId().equals(farmerId) || Boolean.TRUE.equals(bh.getIsRemoved())) {
                    throw new BusinessRuleException("Active beehive does not belong to farmer");
                }
                existingLink = collateralRepository.findByBeehiveIdForUpdate(sourceAssetId)
                        .or(() -> collateralRepository.findByBeehiveId(sourceAssetId));
                BigDecimal derived = deriveBeehiveValue(bh);
                if (resolvedEstimated == null) resolvedEstimated = derived;
                if (resolvedCurrent == null) resolvedCurrent = derived;
                if (resolvedPhoto == null) resolvedPhoto = bh.getPhotoUrl();
                builder.beehive(bh);
            }
            case HOUSE -> {
                FarmerHouse house = farmerHouseRepository.findById(sourceAssetId)
                        .orElseThrow(() -> new ResourceNotFoundException("Farmer house not found: " + sourceAssetId));
                if (!house.getFarmer().getId().equals(farmerId) || Boolean.TRUE.equals(house.getIsRemoved())) {
                    throw new BusinessRuleException("Active house does not belong to farmer");
                }
                existingLink = collateralRepository.findByHouseIdForUpdate(sourceAssetId)
                        .or(() -> collateralRepository.findByHouseId(sourceAssetId));
                if (resolvedEstimated == null) resolvedEstimated = house.getEstimatedValue();
                if (resolvedCurrent == null) resolvedCurrent = house.getEstimatedValue();
                if (resolvedPhoto == null) resolvedPhoto = house.getPhotoUrl();
                builder.house(house);
            }
            case OTHER -> {
                OtherAsset oa = otherAssetService.requireOtherAsset(sourceAssetId);
                if (!oa.getFarmer().getId().equals(farmerId) || Boolean.TRUE.equals(oa.getIsRemoved())) {
                    throw new BusinessRuleException("Active other asset does not belong to farmer");
                }
                existingLink = collateralRepository.findByOtherAssetIdForUpdate(sourceAssetId)
                        .or(() -> collateralRepository.findByOtherAssetId(sourceAssetId));
                if (resolvedEstimated == null) resolvedEstimated = oa.getEstimatedValue();
                if (resolvedCurrent == null) resolvedCurrent = oa.getEstimatedValue();
                if (resolvedPhoto == null) resolvedPhoto = oa.getPhotoUrl();
                builder.otherAsset(oa);
            }
        }

        if (existingLink.isPresent()) {
            CollateralAsset existing = existingLink.get();
            if (!Boolean.TRUE.equals(existing.getIsRemoved())) {
                if (failIfAlreadyActive) {
                    throw new ConflictException("This asset is already registered as active collateral");
                }
                return existing;
            }
            existing.setFarmer(farmer);
            existing.setEstimatedValue(resolvedEstimated);
            existing.setCurrentValue(resolvedCurrent != null ? resolvedCurrent : resolvedEstimated);
            existing.setStatus(CollateralStatus.FREE);
            existing.setPhotoUrl(resolvedPhoto);
            existing.setIsRemoved(false);
            existing.setRemovalReason(null);
            existing.setRemovedAt(null);
            return collateralRepository.save(existing);
        }

        return collateralRepository.save(builder
                .estimatedValue(resolvedEstimated)
                .currentValue(resolvedCurrent != null ? resolvedCurrent : resolvedEstimated)
                .photoUrl(resolvedPhoto)
                .build());
    }

    @Transactional(readOnly = true)
    public List<FarmerPropertyCollateralOption> listAllFarmerPropertiesForCollateral(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);

        List<CollateralAsset> existingAssets = collateralRepository.findByFarmerId(farmerId).stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                .toList();

        Map<UUID, CollateralAsset> byLand = new HashMap<>();
        Map<UUID, CollateralAsset> byLivestock = new HashMap<>();
        Map<UUID, CollateralAsset> byBeehive = new HashMap<>();
        Map<UUID, CollateralAsset> byHouse = new HashMap<>();
        Map<UUID, CollateralAsset> byOther = new HashMap<>();

        for (CollateralAsset c : existingAssets) {
            if (c.getLandPlot() != null) byLand.put(c.getLandPlot().getId(), c);
            if (c.getLivestock() != null) byLivestock.put(c.getLivestock().getId(), c);
            if (c.getBeehive() != null) byBeehive.put(c.getBeehive().getId(), c);
            if (c.getHouse() != null) byHouse.put(c.getHouse().getId(), c);
            if (c.getOtherAsset() != null) byOther.put(c.getOtherAsset().getId(), c);
        }

        List<FarmerPropertyCollateralOption> options = new ArrayList<>();

        for (LandPlot p : landPlotRepository.findByFarmerId(farmerId)) {
            if (Boolean.TRUE.equals(p.getIsRemoved())) continue;
            String label = (p.getLandName() != null && !p.getLandName().isBlank() ? p.getLandName() : "Land Plot")
                    + " (" + p.getAreaSize() + " " + p.getAreaUnit() + ")";
            options.add(toOption(byLand.get(p.getId()), CollateralAssetType.LAND, p.getId(),
                    label, null, p.getPhotoUrl()));
        }

        for (Livestock l : livestockRepository.findByFarmerId(farmerId)) {
            if (Boolean.TRUE.equals(l.getIsRemoved())) continue;
            String typeName = l.getLivestockType() != null ? l.getLivestockType().getName() : "Livestock";
            String label = typeName + " (" + l.getQuantity() + (l.getBreed() != null && !l.getBreed().isBlank() ? " • " + l.getBreed() : "") + ")";
            options.add(toOption(byLivestock.get(l.getId()), CollateralAssetType.LIVESTOCK, l.getId(),
                    label, deriveLivestockValue(l), l.getPhotoUrl()));
        }

        for (Beehive b : beehiveRepository.findByFarmerId(farmerId)) {
            if (Boolean.TRUE.equals(b.getIsRemoved())) continue;
            String label = (b.getHiveType() != null && !b.getHiveType().isBlank() ? b.getHiveType() : "Beehive")
                    + " (" + b.getQuantity() + " hives)";
            options.add(toOption(byBeehive.get(b.getId()), CollateralAssetType.BEEHIVE, b.getId(),
                    label, deriveBeehiveValue(b), b.getPhotoUrl()));
        }

        for (FarmerHouse h : farmerHouseRepository.findByFarmerId(farmerId)) {
            if (Boolean.TRUE.equals(h.getIsRemoved())) continue;
            String label = (h.getHouseType() != null && !h.getHouseType().isBlank() ? h.getHouseType() : "House")
                    + (h.getOwnershipStatus() != null && !h.getOwnershipStatus().isBlank() ? " • " + h.getOwnershipStatus() : "");
            options.add(toOption(byHouse.get(h.getId()), CollateralAssetType.HOUSE, h.getId(),
                    label, h.getEstimatedValue(), h.getPhotoUrl()));
        }

        for (OtherAsset o : otherAssetRepository.findByFarmerId(farmerId)) {
            if (Boolean.TRUE.equals(o.getIsRemoved())) continue;
            String label = o.getAssetName()
                    + (o.getQuantity() != null ? " (" + o.getQuantity() + ")" : "");
            options.add(toOption(byOther.get(o.getId()), CollateralAssetType.OTHER, o.getId(),
                    label, o.getEstimatedValue(), o.getPhotoUrl()));
        }

        return options;
    }

    private FarmerPropertyCollateralOption toOption(CollateralAsset registered,
                                                    CollateralAssetType type,
                                                    UUID sourceId,
                                                    String label,
                                                    BigDecimal defaultVal,
                                                    String defaultPhoto) {
        if (registered != null) {
            return new FarmerPropertyCollateralOption(
                    registered.getId(),
                    type,
                    sourceId,
                    label,
                    registered.getEstimatedValue() != null ? registered.getEstimatedValue() : defaultVal,
                    registered.getCurrentValue() != null ? registered.getCurrentValue() : (registered.getEstimatedValue() != null ? registered.getEstimatedValue() : defaultVal),
                    registered.getStatus(),
                    registered.getPhotoUrl() != null ? registered.getPhotoUrl() : defaultPhoto,
                    true
            );
        }
        return new FarmerPropertyCollateralOption(
                null,
                type,
                sourceId,
                label,
                defaultVal,
                defaultVal,
                CollateralStatus.FREE,
                defaultPhoto,
                false
        );
    }

    private BigDecimal deriveLivestockValue(Livestock l) {
        if (l.getTotalValue() != null) return l.getTotalValue();
        if (l.getUnitValue() != null && l.getQuantity() != null) {
            return l.getUnitValue().multiply(BigDecimal.valueOf(l.getQuantity()));
        }
        return null;
    }

    private BigDecimal deriveBeehiveValue(Beehive b) {
        if (b.getTotalValue() != null) return b.getTotalValue();
        if (b.getUnitValue() != null && b.getQuantity() != null) {
            return b.getUnitValue().multiply(BigDecimal.valueOf(b.getQuantity()));
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<CollateralAssetResponse> listByFarmer(UUID farmerId, CollateralStatus status) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        List<CollateralAsset> assets = status != null
                ? collateralRepository.findByFarmerIdAndStatus(farmerId, status)
                : collateralRepository.findByFarmerId(farmerId);
        return assets.stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CollateralAssetResponse updateValue(UUID collateralId, UpdateCollateralValueRequest req) {
        CollateralAsset asset = requireCollateral(collateralId);
        if (Boolean.TRUE.equals(asset.getIsRemoved())) {
            throw new BusinessRuleException("Cannot update a removed collateral asset");
        }
        scopeService.assertCanManageFarmer(asset.getFarmer());
        BigDecimal oldVal = asset.getCurrentValue();
        asset.setCurrentValue(req.newValue());
        CollateralAsset saved = collateralRepository.save(asset);

        historyRepository.save(CollateralValueHistory.builder()
                .collateralAsset(saved)
                .oldValue(oldVal)
                .newValue(req.newValue())
                .changedBy(securityUtils.currentUser())
                .changeDate(LocalDateTime.now())
                .reason(req.reason())
                .build());

        historyService.record(asset.getFarmer(), "COLLATERAL", collateralId,
                asset.getAssetType().name() + " Collateral", "VALUE_UPDATED",
                req.reason(), null,
                oldVal != null ? oldVal.toString() : "—",
                req.newValue() != null ? req.newValue().toString() : "—");

        auditService.log("UPDATE_VALUE", "collateral_assets", collateralId,
                oldVal != null ? Map.of("currentValue", oldVal) : null,
                Map.of("currentValue", req.newValue()));
        return toResponse(saved);
    }

    @Transactional
    public void removeCollateral(UUID collateralId, RemoveWithReasonRequest req) {
        CollateralAsset asset = requireCollateral(collateralId);
        if (Boolean.TRUE.equals(asset.getIsRemoved())) {
            throw new BusinessRuleException("Collateral asset is already removed");
        }
        scopeService.assertCanManageFarmer(asset.getFarmer());
        if (asset.getStatus() == CollateralStatus.LOCKED) {
            throw new BusinessRuleException("Cannot remove a LOCKED collateral asset while it secures an active loan.");
        }
        String eventType = req.eventType() != null && !req.eventType().isBlank() ? req.eventType().trim().toUpperCase() : "REMOVED";
        String label = asset.getAssetType().name() + " Collateral";
        String oldSummary = label + " (Value: " + asset.getCurrentValue() + ", Status: " + asset.getStatus() + ")";

        asset.setIsRemoved(true);
        asset.setRemovalReason(req.reason());
        asset.setRemovedAt(LocalDateTime.now());
        collateralRepository.save(asset);

        historyService.record(asset.getFarmer(), "COLLATERAL", asset.getId(), label,
                eventType, req.reason(), req.eventDate(), oldSummary, "Removed (" + eventType + ")");
    }

    @Transactional(readOnly = true)
    public List<CollateralValueHistoryResponse> listHistory(UUID collateralId) {
        CollateralAsset asset = requireCollateral(collateralId);
        scopeService.assertCanViewFarmer(asset.getFarmer());
        return historyRepository.findByCollateralAssetIdOrderByChangeDateDesc(collateralId).stream()
                .map(h -> new CollateralValueHistoryResponse(
                        h.getId(),
                        collateralId,
                        h.getOldValue(),
                        h.getNewValue(),
                        h.getChangedBy() != null ? h.getChangedBy().getId() : null,
                        h.getChangeDate(),
                        h.getReason()
                ))
                .toList();
    }

    public CollateralAsset requireCollateral(UUID id) {
        return collateralRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collateral asset not found: " + id));
    }

    private CollateralAssetResponse toResponse(CollateralAsset c) {
        return new CollateralAssetResponse(
                c.getId(),
                c.getFarmer().getId(),
                c.getAssetType(),
                c.getLandPlot() != null ? c.getLandPlot().getId() : null,
                c.getLivestock() != null ? c.getLivestock().getId() : null,
                c.getBeehive() != null ? c.getBeehive().getId() : null,
                c.getHouse() != null ? c.getHouse().getId() : null,
                c.getOtherAsset() != null ? c.getOtherAsset().getId() : null,
                c.getEstimatedValue(),
                c.getCurrentValue(),
                c.getStatus(),
                c.getPhotoUrl(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
