package com.farmermanagement.sync.service;

import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.sync.dto.SyncDtos.*;
import com.farmermanagement.sync.entity.SyncRecord;
import com.farmermanagement.sync.entity.SyncStatus;
import com.farmermanagement.sync.repository.SyncRecordRepository;
import com.farmermanagement.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SyncService {

    private final SyncRecordRepository syncRecordRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public SyncRecordResponse queueRecord(SyncRecordRequest req) {
        UUID userId = securityUtils.currentUserId();
        if (req.entityId() != null && syncRecordRepository
                .existsByUserIdAndOperationTypeAndEntityNameAndEntityIdAndStatusNot(
                        userId, req.operationType(), req.entityName(), req.entityId(), SyncStatus.FAILED)) {
            throw new ConflictException("Duplicate sync record already queued or synced for entity: " + req.entityId());
        }
        SyncRecord saved = syncRecordRepository.save(SyncRecord.builder()
                .user(securityUtils.currentUser())
                .deviceId(req.deviceId())
                .operationType(req.operationType())
                .entityName(req.entityName())
                .entityId(req.entityId())
                .payload(req.payload())
                .status(SyncStatus.PENDING)
                .retryCount(0)
                .build());
        return toResponse(saved);
    }

    @Transactional
    public SyncRecordResponse updateStatus(UUID syncId, SyncRecordUpdateRequest req) {
        SyncRecord record = syncRecordRepository.findById(syncId)
                .orElseThrow(() -> new ResourceNotFoundException("Sync record not found: " + syncId));
        if (!securityUtils.hasRole(RoleName.SUPER_ADMIN)
                && !record.getUser().getId().equals(securityUtils.currentUserId())) {
            throw new ForbiddenOperationException("Cannot modify another user's sync record");
        }
        if (record.getStatus() == SyncStatus.SYNCED && req.status() != SyncStatus.SYNCED) {
            throw new BusinessRuleException("Already SYNCED record cannot transition back to " + req.status());
        }
        record.setStatus(req.status());
        record.setErrorMessage(req.errorMessage());
        if (req.status() == SyncStatus.FAILED) {
            record.setRetryCount(record.getRetryCount() + 1);
        } else if (req.status() == SyncStatus.SYNCED) {
            record.setSyncedAt(LocalDateTime.now());
            record.setErrorMessage(null);
        }
        return toResponse(syncRecordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<SyncRecordResponse> listPendingForCurrentUser() {
        return syncRecordRepository.findByUserIdAndStatus(securityUtils.currentUserId(), SyncStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SyncRecordResponse> listAll(SyncStatus status) {
        List<SyncRecord> rows = status != null ? syncRecordRepository.findByStatus(status) : syncRecordRepository.findAll();
        return rows.stream().map(this::toResponse).toList();
    }

    private SyncRecordResponse toResponse(SyncRecord s) {
        return new SyncRecordResponse(s.getId(), s.getUser().getId(), s.getDeviceId(), s.getOperationType(),
                s.getEntityName(), s.getEntityId(), s.getPayload(), s.getStatus(),
                s.getRetryCount(), s.getErrorMessage(), s.getCreatedAt(), s.getSyncedAt());
    }
}
