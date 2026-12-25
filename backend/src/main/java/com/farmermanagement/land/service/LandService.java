package com.farmermanagement.land.service;

import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.land.dto.LandDtos.*;
import com.farmermanagement.land.entity.LandCrop;
import com.farmermanagement.land.entity.LandDocument;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.land.repository.LandCropRepository;
import com.farmermanagement.land.repository.LandDocumentRepository;
import com.farmermanagement.land.repository.LandPlotRepository;
import com.farmermanagement.security.AccessScopeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LandService {

    private final LandPlotRepository landPlotRepository;
    private final LandCropRepository landCropRepository;
    private final LandDocumentRepository landDocumentRepository;
    private final CollateralAssetRepository collateralRepository;
    private final FarmerRegistrationService farmerService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;

    @Transactional
    public LandPlotResponse createLandPlot(UUID farmerId, LandPlotRequest req) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        LandPlot saved = landPlotRepository.save(LandPlot.builder()
                .farmer(farmer)
                .landName(req.landName())
                .areaSize(req.areaSize())
                .areaUnit(req.areaUnit())
                .latitude(req.latitude())
                .longitude(req.longitude())
                .locationDescription(req.locationDescription())
                .ownershipType(req.ownershipType())
                .currentStatus(req.currentStatus())
                .photoUrl(req.photoUrl())
                .build());
        return toLandPlotResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LandPlotResponse> listLandPlots(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return landPlotRepository.findByFarmerId(farmerId).stream()
                .filter(p -> !Boolean.TRUE.equals(p.getIsRemoved()))
                .map(this::toLandPlotResponse)
                .toList();
    }

    @Transactional
    public LandPlotResponse updateLandPlot(UUID plotId, LandPlotRequest req) {
        LandPlot plot = requireLandPlot(plotId);
        assertPlotNotRemoved(plot);
        scopeService.assertCanManageFarmer(plot.getFarmer());

        String label = plot.getLandName() != null ? plot.getLandName() : ("Plot (" + plot.getAreaSize() + " " + plot.getAreaUnit() + ")");
        String oldSummary = label + " • Status: " + plot.getCurrentStatus();

        plot.setLandName(req.landName());
        plot.setAreaSize(req.areaSize());
        plot.setAreaUnit(req.areaUnit());
        plot.setLatitude(req.latitude());
        plot.setLongitude(req.longitude());
        plot.setLocationDescription(req.locationDescription());
        plot.setOwnershipType(req.ownershipType());
        plot.setCurrentStatus(req.currentStatus());
        plot.setPhotoUrl(req.photoUrl());
        LandPlot saved = landPlotRepository.save(plot);

        String newLabel = saved.getLandName() != null ? saved.getLandName() : ("Plot (" + saved.getAreaSize() + " " + saved.getAreaUnit() + ")");
        String newSummary = newLabel + " • Status: " + saved.getCurrentStatus();
        historyService.record(plot.getFarmer(), "LAND", saved.getId(), newLabel,
                "UPDATED", "Land plot updated", null, oldSummary, newSummary);
        return toLandPlotResponse(saved);
    }

    @Transactional
    public LandPlotResponse recordLandEvent(UUID plotId, LandEventRequest req) {
        LandPlot plot = requireLandPlot(plotId);
        assertPlotNotRemoved(plot);
        scopeService.assertCanManageFarmer(plot.getFarmer());

        String normalized = req.eventType().trim().toUpperCase(Locale.ROOT);
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        String label = (plot.getLandName() != null ? plot.getLandName() : "Land Plot")
                + " (" + plot.getAreaSize() + " " + plot.getAreaUnit() + ")";
        String oldSummary = "Status: " + plot.getCurrentStatus();

        if (Boolean.TRUE.equals(req.removeRecord())) {
            historyService.archiveLinkedCollateralIfUnlocked(
                    collateralRepository.findByLandPlotId(plotId), normalized, req.reason(), eventDate);
            plot.setIsRemoved(true);
            String r = req.reason() != null && !req.reason().isBlank() ? req.reason() : normalized;
            plot.setRemovalReason(r.length() > 500 ? r.substring(0, 500) : r);
            plot.setRemovedAt(LocalDateTime.now());
        }
        plot.setCurrentStatus(normalized);
        LandPlot saved = landPlotRepository.save(plot);

        String newSummary = Boolean.TRUE.equals(saved.getIsRemoved())
                ? "Removed (" + normalized + ")"
                : "Status: " + saved.getCurrentStatus();
        historyService.record(plot.getFarmer(), "LAND", saved.getId(), label,
                normalized, req.reason(), eventDate, oldSummary, newSummary);
        return toLandPlotResponse(saved);
    }

    @Transactional
    public void removeLandPlot(UUID plotId, RemoveWithReasonRequest req) {
        LandPlot plot = requireLandPlot(plotId);
        assertPlotNotRemoved(plot);
        scopeService.assertCanManageFarmer(plot.getFarmer());

        String normalized = req.eventType() != null && !req.eventType().isBlank()
                ? req.eventType().trim().toUpperCase(Locale.ROOT)
                : "REMOVED";
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        String label = (plot.getLandName() != null ? plot.getLandName() : "Land Plot")
                + " (" + plot.getAreaSize() + " " + plot.getAreaUnit() + ")";
        String oldSummary = label + " • Status: " + plot.getCurrentStatus();

        historyService.archiveLinkedCollateralIfUnlocked(
                collateralRepository.findByLandPlotId(plotId), normalized, req.reason(), eventDate);

        plot.setCurrentStatus(normalized);
        plot.setIsRemoved(true);
        plot.setRemovalReason(req.reason() != null && req.reason().length() > 500 ? req.reason().substring(0, 500) : req.reason());
        plot.setRemovedAt(LocalDateTime.now());
        landPlotRepository.save(plot);

        historyService.record(plot.getFarmer(), "LAND", plot.getId(), label,
                normalized, req.reason(), eventDate, oldSummary, "Removed (" + normalized + ")");
    }

    @Transactional
    public LandCropResponse addCrop(UUID landPlotId, LandCropRequest req) {
        LandPlot plot = requireLandPlot(landPlotId);
        assertPlotNotRemoved(plot);
        scopeService.assertCanManageFarmer(plot.getFarmer());
        LandCrop saved = landCropRepository.save(LandCrop.builder()
                .landPlot(plot)
                .cropName(req.cropName())
                .season(req.season())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .build());
        return new LandCropResponse(saved.getId(), plot.getId(), saved.getCropName(),
                saved.getSeason(), saved.getStartDate(), saved.getEndDate());
    }

    @Transactional(readOnly = true)
    public List<LandCropResponse> listCrops(UUID landPlotId) {
        LandPlot plot = requireLandPlot(landPlotId);
        if (plot.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(plot.getFarmer());
        return landCropRepository.findByLandPlotId(landPlotId).stream()
                .map(c -> new LandCropResponse(c.getId(), landPlotId, c.getCropName(),
                        c.getSeason(), c.getStartDate(), c.getEndDate()))
                .toList();
    }

    @Transactional
    public LandDocumentResponse addDocument(UUID landPlotId, LandDocumentRequest req) {
        LandPlot plot = requireLandPlot(landPlotId);
        assertPlotNotRemoved(plot);
        scopeService.assertCanManageFarmer(plot.getFarmer());
        LandDocument saved = landDocumentRepository.save(LandDocument.builder()
                .landPlot(plot)
                .documentType(req.documentType())
                .filePath(req.filePath())
                .build());
        return new LandDocumentResponse(saved.getId(), plot.getId(), saved.getDocumentType(),
                saved.getFilePath(), saved.getUploadedAt());
    }

    @Transactional(readOnly = true)
    public List<LandDocumentResponse> listDocuments(UUID landPlotId) {
        LandPlot plot = requireLandPlot(landPlotId);
        if (plot.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(plot.getFarmer());
        return landDocumentRepository.findByLandPlotId(landPlotId).stream()
                .map(d -> new LandDocumentResponse(d.getId(), landPlotId, d.getDocumentType(),
                        d.getFilePath(), d.getUploadedAt()))
                .toList();
    }

    public LandPlot requireLandPlot(UUID landPlotId) {
        return landPlotRepository.findById(landPlotId)
                .orElseThrow(() -> new ResourceNotFoundException("Land plot not found: " + landPlotId));
    }

    private void assertPlotNotRemoved(LandPlot plot) {
        if (plot.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot modify land plot of a deleted farmer");
        }
        if (Boolean.TRUE.equals(plot.getIsRemoved())) {
            throw new BusinessRuleException("Cannot modify a removed land plot");
        }
    }

    private LandPlotResponse toLandPlotResponse(LandPlot p) {
        return new LandPlotResponse(p.getId(), p.getFarmer().getId(), p.getLandName(),
                p.getAreaSize(), p.getAreaUnit(), p.getLatitude(), p.getLongitude(),
                p.getLocationDescription(), p.getOwnershipType(), p.getCurrentStatus(),
                p.getPhotoUrl(), p.getRegisteredAt());
    }
}
