package com.farmermanagement.sync.repository;

import com.farmermanagement.sync.entity.SyncOperationType;
import com.farmermanagement.sync.entity.SyncRecord;
import com.farmermanagement.sync.entity.SyncStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SyncRecordRepository extends JpaRepository<SyncRecord, UUID> {
    List<SyncRecord> findByUserIdAndStatus(UUID userId, SyncStatus status);
    List<SyncRecord> findByStatus(SyncStatus status);
    boolean existsByUserIdAndOperationTypeAndEntityNameAndEntityIdAndStatusNot(
            UUID userId, SyncOperationType operationType, String entityName, UUID entityId, SyncStatus status);
}
