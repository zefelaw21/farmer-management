package com.farmermanagement.sync.dto;

import com.farmermanagement.sync.entity.SyncOperationType;
import com.farmermanagement.sync.entity.SyncStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public final class SyncDtos {

    private SyncDtos() {
    }

    public record SyncRecordRequest(
            @Size(max = 150) String deviceId,
            @NotNull SyncOperationType operationType,
            @NotBlank @Size(max = 100) String entityName,
            UUID entityId,
            Map<String, Object> payload
    ) {
    }

    public record SyncRecordUpdateRequest(
            @NotNull SyncStatus status,
            String errorMessage
    ) {
    }

    public record SyncRecordResponse(
            UUID id, UUID userId, String deviceId, SyncOperationType operationType,
            String entityName, UUID entityId, Map<String, Object> payload,
            SyncStatus status, Integer retryCount, String errorMessage,
            LocalDateTime createdAt, LocalDateTime syncedAt
    ) {
    }
}
