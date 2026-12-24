package com.farmermanagement.farmer.repository;

import com.farmermanagement.farmer.entity.FarmerHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FarmerHistoryRepository extends JpaRepository<FarmerHistoryEntry, UUID> {
    List<FarmerHistoryEntry> findByFarmerIdOrderByRecordedAtDesc(UUID farmerId);
}
