package com.farmermanagement.sync.service;

import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.sync.dto.SyncDtos.SyncRecordRequest;
import com.farmermanagement.sync.entity.SyncOperationType;
import com.farmermanagement.sync.entity.SyncStatus;
import com.farmermanagement.sync.repository.SyncRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    @Mock
    private SyncRecordRepository syncRecordRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private SyncService syncService;

    @Test
    void rejectsDuplicatePendingOrSyncedRecordForSameEntity() {
        UUID userId = UUID.randomUUID();
        UUID entityId = UUID.randomUUID();
        when(securityUtils.currentUserId()).thenReturn(userId);
        when(syncRecordRepository.existsByUserIdAndOperationTypeAndEntityNameAndEntityIdAndStatusNot(
                userId, SyncOperationType.CREATE, "farmers", entityId, SyncStatus.FAILED))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> syncService.queueRecord(
                new SyncRecordRequest("device-1", SyncOperationType.CREATE, "farmers", entityId, Map.of())));
    }
}
