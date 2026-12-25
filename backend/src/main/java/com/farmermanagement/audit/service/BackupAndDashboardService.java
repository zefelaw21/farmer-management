package com.farmermanagement.audit.service;

import com.farmermanagement.audit.dto.AuditDtos.*;
import com.farmermanagement.audit.entity.AuditLog;
import com.farmermanagement.audit.entity.BackupRecord;
import com.farmermanagement.audit.entity.BackupStatus;
import com.farmermanagement.audit.repository.AuditLogRepository;
import com.farmermanagement.audit.repository.BackupRecordRepository;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import com.farmermanagement.marketprice.repository.PriceSuggestionRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.sync.entity.SyncStatus;
import com.farmermanagement.sync.repository.SyncRecordRepository;
import com.farmermanagement.transfer.entity.TransferStatus;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BackupAndDashboardService {

    private final BackupRecordRepository backupRepository;
    private final AuditLogRepository auditLogRepository;
    private final FarmerRepository farmerRepository;
    private final KebeleRepository kebeleRepository;
    private final DaAssignmentRepository daAssignmentRepository;
    private final CollateralAssetRepository collateralRepository;
    private final FarmerTransferRepository transferRepository;
    private final PriceSuggestionRepository priceSuggestionRepository;
    private final SyncRecordRepository syncRecordRepository;
    private final LoanRepository loanRepository;
    private final BankOfficerProfileRepository officerProfileRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public BackupRecordResponse createBackupRecord(BackupRecordRequest req) {
        BackupRecord saved = backupRepository.save(BackupRecord.builder()
                .fileName(req.fileName())
                .filePath(req.filePath())
                .backupType(req.backupType())
                .backupSize(req.backupSize())
                .createdBy(securityUtils.currentUser())
                .status(req.status() != null ? req.status() : BackupStatus.COMPLETED)
                .build());
        return toBackupResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BackupRecordResponse> listBackups() {
        return backupRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(b -> !Boolean.TRUE.equals(b.getIsDeleted()))
                .map(this::toBackupResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BackupRecordResponse> listTrashedBackups() {
        return backupRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(b -> Boolean.TRUE.equals(b.getIsDeleted()))
                .sorted((a, b) -> compareDatesDesc(a.getDeletedAt(), b.getDeletedAt()))
                .map(this::toBackupResponse)
                .toList();
    }

    @Transactional
    public void moveBackupToTrash(UUID backupId) {
        BackupRecord backup = requireBackup(backupId);
        backup.setIsDeleted(true);
        backup.setDeletedAt(LocalDateTime.now());
        backupRepository.save(backup);
    }

    @Transactional
    public BackupRecordResponse restoreBackup(UUID backupId) {
        BackupRecord backup = requireBackup(backupId);
        backup.setIsDeleted(false);
        backup.setDeletedAt(null);
        return toBackupResponse(backupRepository.save(backup));
    }

    @Transactional
    public void permanentDeleteBackup(UUID backupId) {
        backupRepository.delete(requireBackup(backupId));
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listAuditLogs() {
        return auditLogRepository.findAll().stream()
                .filter(a -> !Boolean.TRUE.equals(a.getIsDeleted()))
                .map(this::toAuditLogResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listTrashedAuditLogs() {
        return auditLogRepository.findAll().stream()
                .filter(a -> Boolean.TRUE.equals(a.getIsDeleted()))
                .sorted((a, b) -> compareDatesDesc(a.getDeletedAt(), b.getDeletedAt()))
                .map(this::toAuditLogResponse)
                .toList();
    }

    @Transactional
    public void moveAuditLogToTrash(UUID logId) {
        AuditLog log = requireAuditLog(logId);
        log.setIsDeleted(true);
        log.setDeletedAt(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Transactional
    public AuditLogResponse restoreAuditLog(UUID logId) {
        AuditLog log = requireAuditLog(logId);
        log.setIsDeleted(false);
        log.setDeletedAt(null);
        return toAuditLogResponse(auditLogRepository.save(log));
    }

    @Transactional
    public void permanentDeleteAuditLog(UUID logId) {
        auditLogRepository.delete(requireAuditLog(logId));
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary() {
        if (securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            long activeFarmers = farmerRepository.findByStatus(FarmerStatus.ACTIVE).size();
            long kebeles = kebeleRepository.count();
            List<CollateralAsset> activeCollaterals = collateralRepository.findAll().stream()
                    .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                    .toList();
            long freeCollaterals = activeCollaterals.stream()
                    .filter(c -> c.getStatus() == CollateralStatus.FREE).count();
            long lockedCollaterals = activeCollaterals.stream()
                    .filter(c -> c.getStatus() == CollateralStatus.LOCKED).count();
            long activeLoans = loanRepository.countByStatus(LoanStatus.ACTIVE);
            BigDecimal outstandingBalance = loanRepository.findAll().stream()
                    .filter(l -> l.getStatus() == LoanStatus.ACTIVE || l.getStatus() == LoanStatus.DEFAULTED)
                    .map(Loan::getOutstandingBalance)
                    .filter(v -> v != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long pendingTransfers = transferRepository.findAll().stream()
                    .filter(t -> t.getStatus() == TransferStatus.PENDING).count();
            long pendingSuggestions = priceSuggestionRepository.findByStatus(PriceSuggestionStatus.PENDING).size();
            long pendingSync = syncRecordRepository.findByStatus(SyncStatus.PENDING).size();

            return new DashboardSummaryResponse(
                    activeFarmers,
                    kebeles,
                    activeLoans,
                    freeCollaterals,
                    lockedCollaterals,
                    pendingTransfers,
                    pendingSuggestions,
                    pendingSync,
                    outstandingBalance
            );
        }

        UUID userId = securityUtils.currentUserId();
        if (securityUtils.hasRole(RoleName.DA)) {
            UUID assignedKebeleId = daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(userId)
                    .map(a -> a.getKebele().getId())
                    .or(() -> kebeleRepository.findByCurrentDaUserId(userId).map(Kebele::getId))
                    .orElse(null);
            if (assignedKebeleId == null) {
                return new DashboardSummaryResponse(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, BigDecimal.ZERO);
            }
            long activeFarmers = farmerRepository.findByCurrentKebeleIdAndStatus(assignedKebeleId, FarmerStatus.ACTIVE).size();
            List<CollateralAsset> kebeleCollaterals = collateralRepository.findAll().stream()
                    .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                    .filter(c -> c.getFarmer() != null && c.getFarmer().getCurrentKebele() != null
                            && assignedKebeleId.equals(c.getFarmer().getCurrentKebele().getId()))
                    .toList();
            long freeCollaterals = kebeleCollaterals.stream()
                    .filter(c -> c.getStatus() == CollateralStatus.FREE).count();
            long lockedCollaterals = kebeleCollaterals.stream()
                    .filter(c -> c.getStatus() == CollateralStatus.LOCKED).count();
            long pendingTransfers = transferRepository.findAll().stream()
                    .filter(t -> t.getStatus() == TransferStatus.PENDING)
                    .filter(t -> (t.getOldKebele() != null && assignedKebeleId.equals(t.getOldKebele().getId()))
                            || (t.getNewKebele() != null && assignedKebeleId.equals(t.getNewKebele().getId())))
                    .count();
            long pendingSync = syncRecordRepository.findByUserIdAndStatus(userId, SyncStatus.PENDING).size();

            return new DashboardSummaryResponse(
                    activeFarmers,
                    1L,
                    0L,
                    freeCollaterals,
                    lockedCollaterals,
                    pendingTransfers,
                    0L,
                    pendingSync,
                    BigDecimal.ZERO
            );
        }

        BankOfficerProfile officer = officerProfileRepository.findByUserIdAndIsActiveTrue(userId).orElse(null);
        if (officer == null || officer.getBank() == null || Boolean.FALSE.equals(officer.getBank().getIsActive())) {
            return new DashboardSummaryResponse(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, BigDecimal.ZERO);
        }

        if (officer.getOfficerType() == com.farmermanagement.bank.entity.BankOfficerType.SUB_OFFICER
                && officer.getBranch() != null) {
            if (Boolean.FALSE.equals(officer.getBranch().getIsActive())) {
                return new DashboardSummaryResponse(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, BigDecimal.ZERO);
            }
            List<Loan> branchLoans = loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(officer.getBranch().getId());
            long activeLoans = branchLoans.stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count();
            BigDecimal outstandingBalance = branchLoans.stream()
                    .filter(l -> l.getStatus() == LoanStatus.ACTIVE || l.getStatus() == LoanStatus.DEFAULTED)
                    .map(Loan::getOutstandingBalance)
                    .filter(v -> v != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new DashboardSummaryResponse(0L, 0L, activeLoans, 0L, 0L, 0L, 0L, 0L, outstandingBalance);
        }

        UUID bankId = officer.getBank().getId();
        long activeLoans = loanRepository.countByBankIdAndStatus(bankId, LoanStatus.ACTIVE);
        BigDecimal outstandingBalance = loanRepository.findByBankIdOrderByCreatedAtDesc(bankId).stream()
                .filter(l -> l.getStatus() == LoanStatus.ACTIVE || l.getStatus() == LoanStatus.DEFAULTED)
                .map(Loan::getOutstandingBalance)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardSummaryResponse(
                0L,
                0L,
                activeLoans,
                0L,
                0L,
                0L,
                0L,
                0L,
                outstandingBalance
        );
    }

    private BackupRecord requireBackup(UUID id) {
        return backupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Backup record not found: " + id));
    }

    private AuditLog requireAuditLog(UUID id) {
        return auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Audit log not found: " + id));
    }

    private int compareDatesDesc(LocalDateTime a, LocalDateTime b) {
        if (a == null && b == null) return 0;
        if (a == null) return 1;
        if (b == null) return -1;
        return b.compareTo(a);
    }

    private BackupRecordResponse toBackupResponse(BackupRecord b) {
        return new BackupRecordResponse(b.getId(), b.getFileName(), b.getFilePath(), b.getBackupType(),
                b.getBackupSize(), b.getCreatedBy() != null ? b.getCreatedBy().getId() : null,
                b.getStatus(), b.getCreatedAt(), b.getDeletedAt());
    }

    private AuditLogResponse toAuditLogResponse(AuditLog a) {
        return new AuditLogResponse(
                a.getId(),
                a.getUser() != null ? a.getUser().getId() : null,
                a.getAction(),
                a.getEntityName(),
                a.getEntityId(),
                a.getOldValues(),
                a.getNewValues(),
                a.getIpAddress(),
                a.getCreatedAt(),
                a.getDeletedAt()
        );
    }
}
