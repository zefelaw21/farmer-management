package com.farmermanagement.farmer.service;

import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerHouseRequest;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerHouseResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerHouse;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.security.AccessScopeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FarmerHouseService {

    private final FarmerHouseRepository houseRepository;
    private final CollateralAssetRepository collateralRepository;
    private final FarmerRegistrationService registrationService;
    private final FarmerLookupService lookupService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;

    @Transactional
    public FarmerHouseResponse add(UUID farmerId, FarmerHouseRequest req) {
        Farmer farmer = registrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        FarmerHouse saved = houseRepository.save(FarmerHouse.builder()
                .farmer(farmer)
                .houseType(req.houseType())
                .ownershipStatus(req.ownershipStatus())
                .description(req.description())
                .estimatedValue(req.estimatedValue())
                .photoUrl(req.photoUrl())
                .build());
        return lookupService.toHouseResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FarmerHouseResponse> list(UUID farmerId) {
        Farmer farmer = registrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return houseRepository.findByFarmerId(farmerId).stream()
                .filter(h -> !Boolean.TRUE.equals(h.getIsRemoved()))
                .map(lookupService::toHouseResponse)
                .toList();
    }

    @Transactional
    public FarmerHouseResponse update(UUID houseId, FarmerHouseRequest req) {
        FarmerHouse house = requireActiveHouse(houseId);
        Farmer farmer = house.getFarmer();
        scopeService.assertCanManageFarmer(farmer);

        String oldSummary = (house.getHouseType() != null ? house.getHouseType() : "House")
                + " • " + (house.getOwnershipStatus() != null ? house.getOwnershipStatus() : "—");
        house.setHouseType(req.houseType());
        house.setOwnershipStatus(req.ownershipStatus());
        house.setDescription(req.description());
        house.setEstimatedValue(req.estimatedValue());
        house.setPhotoUrl(req.photoUrl());
        FarmerHouse saved = houseRepository.save(house);

        String newSummary = (saved.getHouseType() != null ? saved.getHouseType() : "House")
                + " • " + (saved.getOwnershipStatus() != null ? saved.getOwnershipStatus() : "—");
        historyService.record(farmer, "HOUSE", saved.getId(), saved.getHouseType() != null ? saved.getHouseType() : "House",
                "UPDATED", "House updated", null, oldSummary, newSummary);
        return lookupService.toHouseResponse(saved);
    }

    @Transactional
    public void remove(UUID houseId, RemoveWithReasonRequest req) {
        FarmerHouse house = requireActiveHouse(houseId);
        Farmer farmer = house.getFarmer();
        scopeService.assertCanManageFarmer(farmer);

        String eventType = req.eventType() != null && !req.eventType().isBlank() ? req.eventType().trim().toUpperCase() : "REMOVED";
        historyService.archiveLinkedCollateralIfUnlocked(
                collateralRepository.findByHouseId(houseId), eventType, req.reason(), req.eventDate());

        String label = house.getHouseType() != null ? house.getHouseType() : "House";
        String oldSummary = label + " • " + (house.getOwnershipStatus() != null ? house.getOwnershipStatus() : "—");
        if ("SOLD".equals(eventType)) {
            house.setOwnershipStatus("SOLD");
        }
        house.setIsRemoved(true);
        house.setRemovalReason(req.reason());
        house.setRemovedAt(LocalDateTime.now());
        houseRepository.save(house);

        historyService.record(farmer, "HOUSE", house.getId(), label,
                eventType, req.reason(), req.eventDate(), oldSummary, "Removed (" + eventType + ")");
    }

    private FarmerHouse requireActiveHouse(UUID houseId) {
        FarmerHouse house = houseRepository.findById(houseId)
                .orElseThrow(() -> new ResourceNotFoundException("House not found: " + houseId));
        if (house.getFarmer().getStatus() == FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot modify house of an inactive/deleted farmer");
        }
        if (Boolean.TRUE.equals(house.getIsRemoved())) {
            throw new BusinessRuleException("House has already been removed");
        }
        return house;
    }
}
