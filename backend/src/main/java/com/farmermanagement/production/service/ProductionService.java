package com.farmermanagement.production.service;

import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.beekeeping.service.BeekeepingService;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.land.service.LandService;
import com.farmermanagement.livestock.entity.Livestock;
import com.farmermanagement.livestock.service.LivestockService;
import com.farmermanagement.production.dto.ProductionDtos.*;
import com.farmermanagement.production.entity.ProductionRecord;
import com.farmermanagement.production.repository.ProductionRecordRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductionService {

    private final ProductionRecordRepository productionRepository;
    private final FarmerRegistrationService farmerService;
    private final FarmerHistoryService historyService;
    private final LandService landService;
    private final LivestockService livestockService;
    private final BeekeepingService beehiveService;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;

    @Transactional
    public ProductionRecordResponse recordProduction(UUID farmerId, ProductionRecordRequest req) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);

        LandPlot plot = null;
        if (req.landPlotId() != null) {
            plot = landService.requireLandPlot(req.landPlotId());
            if (!plot.getFarmer().getId().equals(farmerId)) {
                throw new BusinessRuleException("Land plot does not belong to farmer");
            }
        }
        Livestock livestock = null;
        if (req.livestockId() != null) {
            livestock = livestockService.requireLivestock(req.livestockId());
            if (!livestock.getFarmer().getId().equals(farmerId)) {
                throw new BusinessRuleException("Livestock does not belong to farmer");
            }
        }
        Beehive beehive = null;
        if (req.beehiveId() != null) {
            beehive = beehiveService.requireBeehive(req.beehiveId());
            if (!beehive.getFarmer().getId().equals(farmerId)) {
                throw new BusinessRuleException("Beehive does not belong to farmer");
            }
        }

        BigDecimal profit = req.profit();
        if (profit == null && req.totalRevenue() != null && req.totalCost() != null) {
            profit = req.totalRevenue().subtract(req.totalCost());
        }

        ProductionRecord saved = productionRepository.save(ProductionRecord.builder()
                .farmer(farmer)
                .landPlot(plot)
                .livestock(livestock)
                .beehive(beehive)
                .productName(req.productName())
                .productionType(req.productionType())
                .quantity(req.quantity())
                .unit(req.unit())
                .productionDate(req.productionDate())
                .season(req.season())
                .totalCost(req.totalCost())
                .totalRevenue(req.totalRevenue())
                .profit(profit)
                .photoUrl(req.photoUrl())
                .recordedBy(securityUtils.currentUser())
                .build());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProductionRecordResponse> listProduction(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return productionRepository.findByFarmerId(farmerId).stream()
                .filter(p -> !Boolean.TRUE.equals(p.getIsRemoved()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductionRecordResponse updateProduction(UUID recordId, ProductionRecordRequest req) {
        ProductionRecord rec = productionRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Production record not found: " + recordId));
        scopeService.assertCanManageFarmer(rec.getFarmer());
        UUID farmerId = rec.getFarmer().getId();

        String oldSummary = rec.getProductName() + " (" + rec.getQuantity() + " " + rec.getUnit() + ")";

        LandPlot plot = null;
        if (req.landPlotId() != null) {
            plot = landService.requireLandPlot(req.landPlotId());
            if (!plot.getFarmer().getId().equals(farmerId)) {
                throw new BusinessRuleException("Land plot does not belong to farmer");
            }
        }
        Livestock livestock = null;
        if (req.livestockId() != null) {
            livestock = livestockService.requireLivestock(req.livestockId());
            if (!livestock.getFarmer().getId().equals(farmerId)) {
                throw new BusinessRuleException("Livestock does not belong to farmer");
            }
        }
        Beehive beehive = null;
        if (req.beehiveId() != null) {
            beehive = beehiveService.requireBeehive(req.beehiveId());
            if (!beehive.getFarmer().getId().equals(farmerId)) {
                throw new BusinessRuleException("Beehive does not belong to farmer");
            }
        }

        BigDecimal profit = req.profit();
        if (profit == null && req.totalRevenue() != null && req.totalCost() != null) {
            profit = req.totalRevenue().subtract(req.totalCost());
        }

        rec.setLandPlot(plot);
        rec.setLivestock(livestock);
        rec.setBeehive(beehive);
        rec.setProductName(req.productName());
        rec.setProductionType(req.productionType());
        rec.setQuantity(req.quantity());
        rec.setUnit(req.unit());
        rec.setProductionDate(req.productionDate());
        rec.setSeason(req.season());
        rec.setTotalCost(req.totalCost());
        rec.setTotalRevenue(req.totalRevenue());
        rec.setProfit(profit);
        rec.setPhotoUrl(req.photoUrl());
        ProductionRecord saved = productionRepository.save(rec);

        String newSummary = saved.getProductName() + " (" + saved.getQuantity() + " " + saved.getUnit() + ")";
        historyService.record(rec.getFarmer(), "PRODUCTION", saved.getId(), saved.getProductName(),
                "UPDATED", "Production record updated", saved.getProductionDate(), oldSummary, newSummary);
        return toResponse(saved);
    }

    @Transactional
    public void removeProduction(UUID recordId, RemoveWithReasonRequest req) {
        ProductionRecord rec = productionRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Production record not found: " + recordId));
        scopeService.assertCanManageFarmer(rec.getFarmer());

        String eventType = req.eventType() != null && !req.eventType().isBlank() ? req.eventType().trim().toUpperCase() : "REMOVED";
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        String oldSummary = rec.getProductName() + " (" + rec.getQuantity() + " " + rec.getUnit() + ")";

        rec.setIsRemoved(true);
        rec.setRemovalReason(req.reason());
        rec.setRemovedAt(LocalDateTime.now());
        productionRepository.save(rec);

        historyService.record(rec.getFarmer(), "PRODUCTION", rec.getId(), rec.getProductName(),
                eventType, req.reason(), eventDate, oldSummary, "Removed (" + eventType + ")");
    }

    private ProductionRecordResponse toResponse(ProductionRecord p) {
        return new ProductionRecordResponse(
                p.getId(),
                p.getFarmer().getId(),
                p.getLandPlot() != null ? p.getLandPlot().getId() : null,
                p.getLivestock() != null ? p.getLivestock().getId() : null,
                p.getBeehive() != null ? p.getBeehive().getId() : null,
                p.getProductName(),
                p.getProductionType(),
                p.getQuantity(),
                p.getUnit(),
                p.getProductionDate(),
                p.getSeason(),
                p.getTotalCost(),
                p.getTotalRevenue(),
                p.getProfit(),
                p.getPhotoUrl(),
                p.getRecordedBy() != null ? p.getRecordedBy().getId() : null,
                p.getCreatedAt()
        );
    }
}
