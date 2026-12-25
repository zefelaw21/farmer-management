package com.farmermanagement.livestock.service;

import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.livestock.dto.LivestockDtos.*;
import com.farmermanagement.livestock.entity.Livestock;
import com.farmermanagement.livestock.entity.LivestockEvent;
import com.farmermanagement.livestock.entity.LivestockProduct;
import com.farmermanagement.livestock.entity.LivestockType;
import com.farmermanagement.livestock.repository.LivestockEventRepository;
import com.farmermanagement.livestock.repository.LivestockProductRepository;
import com.farmermanagement.livestock.repository.LivestockRepository;
import com.farmermanagement.livestock.repository.LivestockTypeRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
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
public class LivestockService {

    private final LivestockTypeRepository typeRepository;
    private final LivestockRepository livestockRepository;
    private final LivestockEventRepository eventRepository;
    private final LivestockProductRepository productRepository;
    private final CollateralAssetRepository collateralRepository;
    private final FarmerRegistrationService farmerService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;

    @Transactional
    public LivestockTypeResponse createType(LivestockTypeRequest req) {
        if (typeRepository.findByNameIgnoreCase(req.name()).isPresent()) {
            throw new ConflictException("Livestock type already exists: " + req.name());
        }
        LivestockType saved = typeRepository.save(LivestockType.builder()
                .name(req.name())
                .category(req.category())
                .build());
        return new LivestockTypeResponse(saved.getId(), saved.getName(), saved.getCategory());
    }

    @Transactional(readOnly = true)
    public List<LivestockTypeResponse> listTypes() {
        return typeRepository.findAll().stream()
                .map(t -> new LivestockTypeResponse(t.getId(), t.getName(), t.getCategory()))
                .toList();
    }

    @Transactional
    public LivestockResponse addLivestock(UUID farmerId, LivestockRequest req) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        LivestockType type = typeRepository.findById(req.livestockTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Livestock type not found: " + req.livestockTypeId()));
        Livestock saved = livestockRepository.save(Livestock.builder()
                .farmer(farmer)
                .livestockType(type)
                .breed(req.breed())
                .purpose(req.purpose())
                .quantity(req.quantity())
                .condition(req.condition())
                .unitValue(req.unitValue())
                .totalValue(req.totalValue())
                .photoUrl(req.photoUrl())
                .build());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LivestockResponse> listLivestock(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return livestockRepository.findByFarmerId(farmerId).stream()
                .filter(l -> !Boolean.TRUE.equals(l.getIsRemoved()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LivestockResponse updateLivestock(UUID livestockId, LivestockRequest req) {
        Livestock livestock = requireActiveLivestock(livestockId);
        scopeService.assertCanManageFarmer(livestock.getFarmer());
        LivestockType type = typeRepository.findById(req.livestockTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Livestock type not found: " + req.livestockTypeId()));

        String oldSummary = livestock.getLivestockType().getName() + " (Qty: " + livestock.getQuantity() + ")";
        livestock.setLivestockType(type);
        livestock.setBreed(req.breed());
        livestock.setPurpose(req.purpose());
        livestock.setQuantity(req.quantity());
        livestock.setCondition(req.condition());
        livestock.setUnitValue(req.unitValue());
        if (req.totalValue() != null) {
            livestock.setTotalValue(req.totalValue());
        } else if (req.unitValue() != null && req.quantity() != null) {
            livestock.setTotalValue(req.unitValue().multiply(BigDecimal.valueOf(req.quantity())));
        }
        livestock.setPhotoUrl(req.photoUrl());
        Livestock saved = livestockRepository.save(livestock);

        String typeName = saved.getLivestockType() != null ? saved.getLivestockType().getName() : "Livestock";
        String newSummary = typeName + " (Qty: " + saved.getQuantity() + ")";
        historyService.record(livestock.getFarmer(), "LIVESTOCK", saved.getId(), typeName,
                "UPDATED", "Livestock details updated", null, oldSummary, newSummary);
        return toResponse(saved);
    }

    private static final Set<String> INCREASE_EVENTS = Set.of("BIRTH", "PURCHASE", "ADDED", "GAIN");
    private static final Set<String> DECREASE_EVENTS = Set.of("DEATH", "DIED", "DECEASED", "SALE", "SOLD", "LOST", "SLAUGHTER", "THEFT");

    @Transactional
    public LivestockEventResponse addEvent(UUID livestockId, LivestockEventRequest req) {
        Livestock livestock = requireActiveLivestock(livestockId);
        scopeService.assertCanManageFarmer(livestock.getFarmer());

        long oldQty = livestock.getQuantity() != null ? livestock.getQuantity() : 0L;
        String normalized = req.eventType().trim().toUpperCase(Locale.ROOT);
        applyQuantityAndValueChange(livestock, req.eventType(), req.quantity(), req.unitValue());
        if (livestock.getQuantity() != null && livestock.getQuantity() == 0L && DECREASE_EVENTS.contains(normalized)) {
            String reason = req.description() != null && !req.description().isBlank() ? req.description() : normalized;
            historyService.archiveLinkedCollateralIfUnlocked(
                    collateralRepository.findByLivestockId(livestockId), normalized, reason, req.eventDate());
            livestock.setIsRemoved(true);
            livestock.setRemovalReason(reason.length() > 500 ? reason.substring(0, 500) : reason);
            livestock.setRemovedAt(LocalDateTime.now());
        }
        livestockRepository.save(livestock);

        LivestockEvent saved = eventRepository.save(LivestockEvent.builder()
                .livestock(livestock)
                .eventType(req.eventType())
                .quantity(req.quantity())
                .eventDate(req.eventDate())
                .unitValue(req.unitValue())
                .description(req.description())
                .recordedBy(securityUtils.currentUser())
                .build());

        String label = (livestock.getLivestockType() != null ? livestock.getLivestockType().getName() : "Livestock")
                + (livestock.getBreed() != null && !livestock.getBreed().isBlank() ? " (" + livestock.getBreed() + ")" : "");
        String newSummary = Boolean.TRUE.equals(livestock.getIsRemoved())
                ? "Removed (Qty -> 0 via " + normalized + ")"
                : "Qty: " + livestock.getQuantity();
        historyService.record(livestock.getFarmer(), "LIVESTOCK", livestockId, label,
                normalized, req.description(), req.eventDate(), "Qty: " + oldQty, newSummary);
        return new LivestockEventResponse(saved.getId(), livestockId, saved.getEventType(), saved.getQuantity(),
                saved.getEventDate(), saved.getUnitValue(), saved.getDescription(),
                saved.getRecordedBy() != null ? saved.getRecordedBy().getId() : null);
    }

    @Transactional
    public void removeLivestock(UUID livestockId, RemoveWithReasonRequest req) {
        Livestock livestock = requireActiveLivestock(livestockId);
        scopeService.assertCanManageFarmer(livestock.getFarmer());

        String normalized = req.eventType() != null && !req.eventType().isBlank()
                ? req.eventType().trim().toUpperCase(Locale.ROOT)
                : "REMOVED";
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        long prevQty = livestock.getQuantity() != null ? livestock.getQuantity() : 0L;
        String label = (livestock.getLivestockType() != null ? livestock.getLivestockType().getName() : "Livestock")
                + (livestock.getBreed() != null && !livestock.getBreed().isBlank() ? " (" + livestock.getBreed() + ")" : "");
        String oldSummary = label + " (Qty: " + prevQty + ")";

        historyService.archiveLinkedCollateralIfUnlocked(
                collateralRepository.findByLivestockId(livestockId), normalized, req.reason(), eventDate);

        livestock.setQuantity(0L);
        livestock.setTotalValue(BigDecimal.ZERO);
        livestock.setIsRemoved(true);
        livestock.setRemovalReason(req.reason());
        livestock.setRemovedAt(LocalDateTime.now());
        livestockRepository.save(livestock);

        eventRepository.save(LivestockEvent.builder()
                .livestock(livestock)
                .eventType(normalized)
                .quantity(prevQty)
                .eventDate(eventDate)
                .unitValue(livestock.getUnitValue())
                .description(req.reason())
                .recordedBy(securityUtils.currentUser())
                .build());

        historyService.record(livestock.getFarmer(), "LIVESTOCK", livestock.getId(), label,
                normalized, req.reason(), eventDate, oldSummary, "Removed (" + normalized + ")");
    }

    private void applyQuantityAndValueChange(Livestock livestock, String eventType, Long eventQty, BigDecimal unitValue) {
        if (eventQty == null || eventQty < 0) {
            throw new BusinessRuleException("Event quantity must be non-negative");
        }
        String normalized = eventType.trim().toUpperCase(Locale.ROOT);
        long currentQty = livestock.getQuantity() != null ? livestock.getQuantity() : 0L;
        if (INCREASE_EVENTS.contains(normalized)) {
            livestock.setQuantity(currentQty + eventQty);
        } else if (DECREASE_EVENTS.contains(normalized)) {
            long updatedQty = currentQty - eventQty;
            if (updatedQty < 0) {
                throw new BusinessRuleException("Livestock quantity cannot become negative");
            }
            livestock.setQuantity(updatedQty);
        }
        if (unitValue != null) {
            livestock.setUnitValue(unitValue);
        }
        if (livestock.getUnitValue() != null && livestock.getQuantity() != null) {
            livestock.setTotalValue(livestock.getUnitValue().multiply(BigDecimal.valueOf(livestock.getQuantity())));
        }
    }

    @Transactional(readOnly = true)
    public List<LivestockEventResponse> listEvents(UUID livestockId) {
        Livestock livestock = requireLivestock(livestockId);
        if (livestock.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(livestock.getFarmer());
        return eventRepository.findByLivestockId(livestockId).stream()
                .map(e -> new LivestockEventResponse(e.getId(), livestockId, e.getEventType(), e.getQuantity(),
                        e.getEventDate(), e.getUnitValue(), e.getDescription(),
                        e.getRecordedBy() != null ? e.getRecordedBy().getId() : null))
                .toList();
    }

    @Transactional
    public LivestockProductResponse addProduct(UUID livestockId, LivestockProductRequest req) {
        Livestock livestock = requireActiveLivestock(livestockId);
        scopeService.assertCanManageFarmer(livestock.getFarmer());
        LivestockProduct saved = productRepository.save(LivestockProduct.builder()
                .livestock(livestock)
                .productType(req.productType())
                .quantity(req.quantity())
                .unit(req.unit())
                .build());
        return new LivestockProductResponse(saved.getId(), livestockId, saved.getProductType(),
                saved.getQuantity(), saved.getUnit(), saved.getRecordedAt());
    }

    @Transactional(readOnly = true)
    public List<LivestockProductResponse> listProducts(UUID livestockId) {
        Livestock livestock = requireLivestock(livestockId);
        if (livestock.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(livestock.getFarmer());
        return productRepository.findByLivestockId(livestockId).stream()
                .map(p -> new LivestockProductResponse(p.getId(), livestockId, p.getProductType(),
                        p.getQuantity(), p.getUnit(), p.getRecordedAt()))
                .toList();
    }

    private Livestock requireActiveLivestock(UUID livestockId) {
        Livestock livestock = requireLivestock(livestockId);
        if (livestock.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot modify livestock of a deleted farmer");
        }
        if (Boolean.TRUE.equals(livestock.getIsRemoved())) {
            throw new BusinessRuleException("Livestock record has already been removed");
        }
        return livestock;
    }

    public Livestock requireLivestock(UUID livestockId) {
        return livestockRepository.findById(livestockId)
                .orElseThrow(() -> new ResourceNotFoundException("Livestock record not found: " + livestockId));
    }

    private LivestockResponse toResponse(Livestock l) {
        return new LivestockResponse(l.getId(), l.getFarmer().getId(), l.getLivestockType().getId(),
                l.getLivestockType().getName(), l.getBreed(), l.getPurpose(), l.getQuantity(),
                l.getCondition(), l.getUnitValue(), l.getTotalValue(), l.getPhotoUrl(), l.getRegisteredAt());
    }
}
