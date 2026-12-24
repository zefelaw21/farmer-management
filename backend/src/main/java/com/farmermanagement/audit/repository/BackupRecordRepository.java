package com.farmermanagement.audit.repository;

import com.farmermanagement.audit.entity.BackupRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BackupRecordRepository extends JpaRepository<BackupRecord, UUID> {
    List<BackupRecord> findAllByOrderByCreatedAtDesc();
}
