package com.farmermanagement.farmer.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerHistoryResponse;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerHistoryEntry;
import com.farmermanagement.farmer.repository.FarmerHistoryRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FarmerHistoryService {

    private final FarmerHistoryRepository historyRepository;
    private final FarmerRegistrationService registrationService;
    private final CollateralAssetRepository collateralRepository;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public void record(Farmer farmer, String category, UUID entityId, String itemLabel,
                       String eventType, String reason, LocalDate eventDate,
                       String oldSummary, String newSummary) {
        User actor = null;
        try {
            actor = securityUtils.currentUser();
        } catch (Exception ignored) {
        }
        FarmerHistoryEntry saved = historyRepository.save(FarmerHistoryEntry.builder()
                .farmer(farmer)
                .category(category)
                .entityId(entityId)
                .itemLabel(itemLabel)
                .eventType(eventType)
                .reason(reason)
                .eventDate(eventDate != null ? eventDate : LocalDate.now())
                .oldSummary(oldSummary)
                .newSummary(newSummary)
                .recordedBy(actor)
                .build());

        Map<String, Object> auditDetails = new LinkedHashMap<>();
        auditDetails.put("category", category);
        auditDetails.put("itemLabel", itemLabel);
        auditDetails.put("eventType", eventType);
        if (reason != null) {
            auditDetails.put("reason", reason);
        }
        if (newSummary != null) {
            auditDetails.put("newSummary", newSummary);
        }
        auditService.log(eventType, category, entityId != null ? entityId : saved.getId(),
                oldSummary != null ? Map.of("summary", oldSummary) : null, auditDetails);
    }

    @Transactional
    public void archiveLinkedCollateralIfUnlocked(Optional<CollateralAsset> maybeCollateral,
                                                    String eventType, String reason, LocalDate eventDate) {
        if (maybeCollateral.isEmpty()) {
            return;
        }
        CollateralAsset col = maybeCollateral.get();
        if (Boolean.TRUE.equals(col.getIsRemoved())) {
            return;
        }
        if (col.getStatus() == CollateralStatus.LOCKED) {
            throw new BusinessRuleException("Cannot remove or sell an asset linked to a LOCKED loan collateral.");
        }
        String archiveReason = "Underlying asset " + eventType + (reason != null && !reason.isBlank() ? ": " + reason : "");
        if (archiveReason.length() > 500) {
            archiveReason = archiveReason.substring(0, 500);
        }
        col.setIsRemoved(true);
        col.setRemovalReason(archiveReason);
        col.setRemovedAt(LocalDateTime.now());
        collateralRepository.save(col);
        record(col.getFarmer(), "COLLATERAL", col.getId(),
                col.getAssetType().name() + " Collateral",
                "REMOVED", archiveReason, eventDate,
                "Status: " + col.getStatus().name(), "Removed with underlying asset");
    }

    @Transactional(readOnly = true)
    public List<FarmerHistoryResponse> listByFarmer(UUID farmerId) {
        Farmer farmer = registrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return historyRepository.findByFarmerIdOrderByRecordedAtDesc(farmerId).stream()
                .map(h -> new FarmerHistoryResponse(
                        h.getId(),
                        farmerId,
                        h.getCategory(),
                        h.getEntityId(),
                        h.getItemLabel(),
                        h.getEventType(),
                        h.getReason(),
                        h.getEventDate(),
                        h.getOldSummary(),
                        h.getNewSummary(),
                        h.getRecordedBy() != null ? h.getRecordedBy().getFullName() : null,
                        h.getRecordedAt()
                ))
                .toList();
    }
}
