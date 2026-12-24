package com.farmermanagement.audit.dto;

import com.farmermanagement.audit.entity.BackupStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record BackupRecordRequest(
            @NotBlank @Size(max = 255) String fileName,
            @NotBlank @Size(max = 500) String filePath,
            @Size(max = 50) String backupType,
            @Min(0) Long backupSize,
            BackupStatus status
    ) {
    }

    public record BackupRecordResponse(
            UUID id, String fileName, String filePath, String backupType,
            Long backupSize, UUID createdBy, BackupStatus status, LocalDateTime createdAt,
            LocalDateTime deletedAt
    ) {
    }

    public record AuditLogResponse(
            UUID id, UUID userId, String action, String entityName, UUID entityId,
            Map<String, Object> oldValues, Map<String, Object> newValues,
            String ipAddress, LocalDateTime createdAt, LocalDateTime deletedAt
    ) {
    }

    public record DashboardSummaryResponse(
            long totalActiveFarmers,
            long totalKebeles,
            long totalActiveLoans,
            long totalFreeCollaterals,
            long totalLockedCollaterals,
            long pendingTransfers,
            long pendingPriceSuggestions,
            long pendingSyncRecords,
            BigDecimal totalOutstandingLoanBalance
    ) {
    }
}
