package com.farmermanagement.transfer.service;

import com.farmermanagement.transfer.dto.TransferDtos.RequestTransferRequest;
import com.farmermanagement.transfer.dto.TransferDtos.TransferResponse;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.transfer.entity.FarmerTransfer;
import com.farmermanagement.transfer.entity.TransferStatus;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import com.farmermanagement.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final FarmerTransferRepository transferRepository;
    private final FarmerRepository farmerRepository;
    private final FarmerIdentifierRepository identifierRepository;
    private final NotificationRepository notificationRepository;
    private final FarmerRegistrationService farmerService;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public TransferResponse requestTransfer(RequestTransferRequest req) {
        Farmer farmer = farmerRepository.findByIdForUpdate(req.farmerId())
                .orElseGet(() -> farmerService.requireActiveFarmer(req.farmerId()));
        if (farmer.getStatus() != com.farmermanagement.farmer.entity.FarmerStatus.ACTIVE) {
            farmerService.requireActiveFarmer(req.farmerId());
        }
        scopeService.assertCanManageFarmer(farmer);

        Kebele oldKebele = farmer.getCurrentKebele();
        Kebele newKebele = scopeService.requireKebele(req.newKebeleId());
        if (oldKebele.getId().equals(newKebele.getId())) {
            throw new BusinessRuleException("New Kebele must be different from current Kebele");
        }
        if (transferRepository.existsByFarmerIdAndStatus(farmer.getId(), TransferStatus.PENDING)) {
            throw new BusinessRuleException("Farmer already has a pending transfer request");
        }

        FarmerTransfer saved = transferRepository.save(FarmerTransfer.builder()
                .farmer(farmer)
                .oldKebele(oldKebele)
                .newKebele(newKebele)
                .oldDa(oldKebele.getCurrentDaUser())
                .newDa(newKebele.getCurrentDaUser())
                .requestedBy(securityUtils.currentUser())
                .requestDate(LocalDateTime.now())
                .status(TransferStatus.PENDING)
                .reason(req.reason())
                .build());

        auditService.log("REQUEST_TRANSFER", "farmer_transfers", saved.getId(),
                Map.of("oldKebeleId", oldKebele.getId().toString()),
                Map.of("newKebeleId", newKebele.getId().toString()));
        notifyUser(newKebele.getCurrentDaUser(), "Farmer Transfer Requested",
                "A transfer request was submitted for farmer " + farmerService.formatFullName(farmer)
                        + " to Kebele " + newKebele.getName(),
                "TRANSFER_REQUESTED", saved.getId());
        return toResponse(saved, null);
    }

    @Transactional
    public TransferResponse approveTransfer(UUID transferId) {
        FarmerTransfer transfer = transferRepository.findByIdForUpdate(transferId)
                .or(() -> transferRepository.findById(transferId))
                .orElseThrow(() -> new com.farmermanagement.common.exception.ResourceNotFoundException("Transfer request not found: " + transferId));
        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessRuleException("Transfer request is not pending");
        }
        if (!securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            scopeService.assertCanManageKebele(transfer.getNewKebele().getId());
        }

        LocalDateTime now = LocalDateTime.now();
        Farmer farmer = farmerRepository.findByIdForUpdate(transfer.getFarmer().getId())
                .orElse(transfer.getFarmer());
        if (farmer.getStatus() == FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot approve transfer for a deleted farmer");
        }

        identifierRepository.findByFarmerIdAndIsCurrentTrue(farmer.getId()).ifPresent(oldId -> {
            oldId.setStatus(FarmerIdentifierStatus.TRANSFERRED);
            oldId.setIsCurrent(false);
            oldId.setEndedAt(now);
            identifierRepository.save(oldId);
        });

        Kebele newKebele = transfer.getNewKebele();
        farmer.setCurrentKebele(newKebele);
        farmerRepository.save(farmer);

        FarmerIdentifier newIdentifier = farmerService.issueIdentifier(farmer, newKebele);

        User approver = securityUtils.currentUser();
        transfer.setStatus(TransferStatus.APPROVED);
        transfer.setApprovedBy(approver);
        transfer.setApprovalDate(now);
        FarmerTransfer saved = transferRepository.save(transfer);

        auditService.log("APPROVE_TRANSFER", "farmer_transfers", saved.getId(),
                Map.of("oldKebeleId", transfer.getOldKebele().getId().toString()),
                Map.of("newKebeleId", newKebele.getId().toString(), "newFarmerCode", newIdentifier.getFarmerCode()));

        notifyTransferDecision(saved, "Farmer Transfer Approved",
                "Farmer transfer to Kebele " + newKebele.getName() + " was approved.",
                "TRANSFER_APPROVED");

        return toResponse(saved, newIdentifier.getFarmerCode());
    }

    @Transactional
    public TransferResponse rejectTransfer(UUID transferId) {
        FarmerTransfer transfer = transferRepository.findByIdForUpdate(transferId)
                .or(() -> transferRepository.findById(transferId))
                .orElseThrow(() -> new com.farmermanagement.common.exception.ResourceNotFoundException("Transfer request not found: " + transferId));
        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessRuleException("Transfer request is not pending");
        }
        if (!securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            scopeService.assertCanManageKebele(transfer.getNewKebele().getId());
        }
        transfer.setStatus(TransferStatus.REJECTED);
        transfer.setApprovedBy(securityUtils.currentUser());
        transfer.setApprovalDate(LocalDateTime.now());
        FarmerTransfer saved = transferRepository.save(transfer);
        notifyTransferDecision(saved, "Farmer Transfer Rejected",
                "Farmer transfer to Kebele " + transfer.getNewKebele().getName() + " was rejected.",
                "TRANSFER_REJECTED");
        return toResponse(saved, null);
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> listByFarmer(UUID farmerId) {
        Farmer farmer = farmerService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return transferRepository.findByFarmerIdOrderByRequestDateDesc(farmerId).stream()
                .map(t -> toResponse(t, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> listForCurrentScope() {
        List<FarmerTransfer> rows = transferRepository.findAll().stream()
                .sorted((a, b) -> {
                    LocalDateTime da = a.getRequestDate();
                    LocalDateTime db = b.getRequestDate();
                    if (da == null && db == null) return 0;
                    if (da == null) return 1;
                    if (db == null) return -1;
                    return db.compareTo(da);
                })
                .toList();
        if (securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            return rows.stream().map(t -> toResponse(t, null)).toList();
        }
        UUID assignedKebeleId = scopeService.requireAssignedKebeleForCurrentDa();
        return rows.stream()
                .filter(t -> (t.getOldKebele() != null && assignedKebeleId.equals(t.getOldKebele().getId()))
                        || (t.getNewKebele() != null && assignedKebeleId.equals(t.getNewKebele().getId())))
                .map(t -> toResponse(t, null))
                .toList();
    }

    private void notifyTransferDecision(FarmerTransfer transfer, String title, String message, String type) {
        notifyUser(transfer.getOldDa(), title, message, type, transfer.getId());
        if (transfer.getRequestedBy() != null && (transfer.getOldDa() == null
                || !transfer.getRequestedBy().getId().equals(transfer.getOldDa().getId()))) {
            notifyUser(transfer.getRequestedBy(), title, message, type, transfer.getId());
        }
    }

    private void notifyUser(User recipient, String title, String message, String type, UUID transferId) {
        if (recipient == null) {
            return;
        }
        notificationRepository.save(Notification.builder()
                .user(recipient)
                .title(title)
                .message(message)
                .notificationType(type)
                .relatedEntityType("farmer_transfers")
                .relatedEntityId(transferId)
                .isRead(false)
                .build());
    }

    private FarmerTransfer requireTransfer(UUID id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer request not found: " + id));
    }

    private TransferResponse toResponse(FarmerTransfer t, String newCode) {
        return new TransferResponse(
                t.getId(),
                t.getFarmer().getId(),
                t.getOldKebele().getId(),
                t.getNewKebele().getId(),
                t.getOldDa() != null ? t.getOldDa().getId() : null,
                t.getNewDa() != null ? t.getNewDa().getId() : null,
                t.getRequestedBy() != null ? t.getRequestedBy().getId() : null,
                t.getApprovedBy() != null ? t.getApprovedBy().getId() : null,
                t.getRequestDate(),
                t.getApprovalDate(),
                t.getStatus(),
                t.getReason(),
                newCode
        );
    }
}
