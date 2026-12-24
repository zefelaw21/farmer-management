package com.farmermanagement.production.repository;

import com.farmermanagement.production.entity.ProductionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProductionRecordRepository extends JpaRepository<ProductionRecord, UUID> {
    List<ProductionRecord> findByFarmerId(UUID farmerId);
}
