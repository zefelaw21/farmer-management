package com.farmermanagement.beekeeping.service;

import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveEventRequest;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveEventResponse;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveRequest;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveResponse;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.HoneyProductionRequest;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.HoneyProductionResponse;

import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.beekeeping.entity.BeehiveEvent;
import com.farmermanagement.beekeeping.entity.HoneyProduction;
import com.farmermanagement.beekeeping.repository.BeehiveEventRepository;
import com.farmermanagement.beekeeping.repository.BeehiveRepository;
import com.farmermanagement.beekeeping.repository.HoneyProductionRepository;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BeekeepingService {

    private final BeehiveRepository beehiveRepository;
    private final BeehiveEventRepository beehiveEventRepository;
    private final HoneyProductionRepository honeyProductionRepository;
    private final CollateralAssetRepository collateralRepository;
    private final FarmerRegistrationService farmerService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;

    @Transactional
    public BeehiveResponse addBeehive(UUID farmerId, BeehiveRequest req) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        Beehive saved = beehiveRepository.save(Beehive.builder()
                .farmer(farmer)
                .hiveType(req.hiveType())
                .quantity(req.quantity())
                .condition(req.condition())
                .unitValue(req.unitValue())
                .totalValue(req.totalValue())
                .photoUrl(req.photoUrl())
                .build());
        return toBeehiveResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BeehiveResponse> listBeehives(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return beehiveRepository.findByFarmerId(farmerId).stream()
                .filter(b -> !Boolean.TRUE.equals(b.getIsRemoved()))
                .map(this::toBeehiveResponse)
                .toList();
    }

    @Transactional
    public BeehiveResponse updateBeehive(UUID beehiveId, BeehiveRequest req) {
        Beehive beehive = requireActiveBeehive(beehiveId);
        scopeService.assertCanManageFarmer(beehive.getFarmer());

        String oldSummary = (beehive.getHiveType() != null ? beehive.getHiveType() : "Beehive")
                + " (Qty: " + beehive.getQuantity() + ")";
        beehive.setHiveType(req.hiveType());
        beehive.setQuantity(req.quantity());
        beehive.setCondition(req.condition());
        beehive.setUnitValue(req.unitValue());
        if (req.totalValue() != null) {
            beehive.setTotalValue(req.totalValue());
        } else if (req.unitValue() != null && req.quantity() != null) {
            beehive.setTotalValue(req.unitValue().multiply(BigDecimal.valueOf(req.quantity())));
        }
        beehive.setPhotoUrl(req.photoUrl());
        Beehive saved = beehiveRepository.save(beehive);

        String label = saved.getHiveType() != null ? saved.getHiveType() : "Beehive";
        historyService.record(beehive.getFarmer(), "BEEHIVE", saved.getId(), label,
                "UPDATED", "Beehive details updated", null, oldSummary, label + " (Qty: " + saved.getQuantity() + ")");
        return toBeehiveResponse(saved);
    }

    private static final Set<String> INCREASE_EVENTS = Set.of("ADDED", "PURCHASE", "SPLIT", "GAIN");
    private static final Set<String> DECREASE_EVENTS = Set.of("DEATH", "DIED", "DAMAGED", "LOST", "SALE", "SOLD");

    @Transactional
    public BeehiveEventResponse addBeehiveEvent(UUID beehiveId, BeehiveEventRequest req) {
        Beehive beehive = requireActiveBeehive(beehiveId);
        scopeService.assertCanManageFarmer(beehive.getFarmer());

        long oldQty = beehive.getQuantity() != null ? beehive.getQuantity() : 0L;
        String normalized = req.eventType().trim().toUpperCase(Locale.ROOT);
        applyQuantityAndValueChange(beehive, req.eventType(), req.quantity());
        if (beehive.getQuantity() != null && beehive.getQuantity() == 0L && DECREASE_EVENTS.contains(normalized)) {
            String reason = req.description() != null && !req.description().isBlank() ? req.description() : normalized;
            historyService.archiveLinkedCollateralIfUnlocked(
                    collateralRepository.findByBeehiveId(beehiveId), normalized, reason, req.eventDate());
            beehive.setIsRemoved(true);
            beehive.setRemovalReason(reason.length() > 500 ? reason.substring(0, 500) : reason);
            beehive.setRemovedAt(LocalDateTime.now());
        }
        beehiveRepository.save(beehive);

        BeehiveEvent saved = beehiveEventRepository.save(BeehiveEvent.builder()
                .beehive(beehive)
                .eventType(req.eventType())
                .quantity(req.quantity())
                .eventDate(req.eventDate())
                .description(req.description())
                .build());

        String label = (beehive.getHiveType() != null ? beehive.getHiveType() : "Beehive");
        String newSummary = Boolean.TRUE.equals(beehive.getIsRemoved())
                ? "Removed (Qty -> 0 via " + normalized + ")"
                : "Qty: " + beehive.getQuantity();
        historyService.record(beehive.getFarmer(), "BEEHIVE", beehiveId, label,
                normalized, req.description(), req.eventDate(), "Qty: " + oldQty, newSummary);
        return new BeehiveEventResponse(saved.getId(), beehiveId, saved.getEventType(),
                saved.getQuantity(), saved.getEventDate(), saved.getDescription());
    }

    @Transactional
    public void removeBeehive(UUID beehiveId, RemoveWithReasonRequest req) {
        Beehive beehive = requireActiveBeehive(beehiveId);
        scopeService.assertCanManageFarmer(beehive.getFarmer());

        String normalized = req.eventType() != null && !req.eventType().isBlank()
                ? req.eventType().trim().toUpperCase(Locale.ROOT)
                : "REMOVED";
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        long prevQty = beehive.getQuantity() != null ? beehive.getQuantity() : 0L;
        String label = beehive.getHiveType() != null ? beehive.getHiveType() : "Beehive";
        String oldSummary = label + " (Qty: " + prevQty + ")";

        historyService.archiveLinkedCollateralIfUnlocked(
                collateralRepository.findByBeehiveId(beehiveId), normalized, req.reason(), eventDate);

        beehive.setQuantity(0L);
        beehive.setTotalValue(BigDecimal.ZERO);
        beehive.setIsRemoved(true);
        beehive.setRemovalReason(req.reason());
        beehive.setRemovedAt(LocalDateTime.now());
        beehiveRepository.save(beehive);

        beehiveEventRepository.save(BeehiveEvent.builder()
                .beehive(beehive)
                .eventType(normalized)
                .quantity(prevQty)
                .eventDate(eventDate)
                .description(req.reason())
                .build());

        historyService.record(beehive.getFarmer(), "BEEHIVE", beehive.getId(), label,
                normalized, req.reason(), eventDate, oldSummary, "Removed (" + normalized + ")");
    }

    private void applyQuantityAndValueChange(Beehive beehive, String eventType, Long eventQty) {
        if (eventQty == null || eventQty < 0) {
            throw new BusinessRuleException("Event quantity must be non-negative");
        }
        String normalized = eventType.trim().toUpperCase(Locale.ROOT);
        long currentQty = beehive.getQuantity() != null ? beehive.getQuantity() : 0L;
        if (INCREASE_EVENTS.contains(normalized)) {
            beehive.setQuantity(currentQty + eventQty);
        } else if (DECREASE_EVENTS.contains(normalized)) {
            long updatedQty = currentQty - eventQty;
            if (updatedQty < 0) {
                throw new BusinessRuleException("Beehive quantity cannot become negative");
            }
            beehive.setQuantity(updatedQty);
        }
        if (beehive.getUnitValue() != null && beehive.getQuantity() != null) {
            beehive.setTotalValue(beehive.getUnitValue().multiply(BigDecimal.valueOf(beehive.getQuantity())));
        }
    }

    @Transactional(readOnly = true)
    public List<BeehiveEventResponse> listBeehiveEvents(UUID beehiveId) {
        Beehive beehive = requireBeehive(beehiveId);
        if (beehive.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(beehive.getFarmer());
        return beehiveEventRepository.findByBeehiveId(beehiveId).stream()
                .map(e -> new BeehiveEventResponse(e.getId(), beehiveId, e.getEventType(),
                        e.getQuantity(), e.getEventDate(), e.getDescription()))
                .toList();
    }

    @Transactional
    public HoneyProductionResponse addHoneyProduction(UUID beehiveId, HoneyProductionRequest req) {
        Beehive beehive = requireActiveBeehive(beehiveId);
        scopeService.assertCanManageFarmer(beehive.getFarmer());
        HoneyProduction saved = honeyProductionRepository.save(HoneyProduction.builder()
                .beehive(beehive)
                .quantity(req.quantity())
                .unit(req.unit())
                .productionDate(req.productionDate())
                .estimatedValue(req.estimatedValue())
                .build());
        return new HoneyProductionResponse(saved.getId(), beehiveId, saved.getQuantity(),
                saved.getUnit(), saved.getProductionDate(), saved.getEstimatedValue());
    }

    @Transactional(readOnly = true)
    public List<HoneyProductionResponse> listHoneyProduction(UUID beehiveId) {
        Beehive beehive = requireBeehive(beehiveId);
        if (beehive.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(beehive.getFarmer());
        return honeyProductionRepository.findByBeehiveId(beehiveId).stream()
                .map(h -> new HoneyProductionResponse(h.getId(), beehiveId, h.getQuantity(),
                        h.getUnit(), h.getProductionDate(), h.getEstimatedValue()))
                .toList();
    }

    private Beehive requireActiveBeehive(UUID id) {
        Beehive beehive = requireBeehive(id);
        if (beehive.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot modify beehive of a deleted farmer");
        }
        if (Boolean.TRUE.equals(beehive.getIsRemoved())) {
            throw new BusinessRuleException("Beehive record has already been removed");
        }
        return beehive;
    }

    public Beehive requireBeehive(UUID id) {
        return beehiveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Beehive not found: " + id));
    }

    private BeehiveResponse toBeehiveResponse(Beehive b) {
        return new BeehiveResponse(b.getId(), b.getFarmer().getId(), b.getHiveType(), b.getQuantity(),
                b.getCondition(), b.getUnitValue(), b.getTotalValue(), b.getPhotoUrl(), b.getRegisteredAt());
    }
}
