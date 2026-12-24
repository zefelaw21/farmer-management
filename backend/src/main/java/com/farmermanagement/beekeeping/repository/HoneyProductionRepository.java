package com.farmermanagement.beekeeping.repository;

import com.farmermanagement.beekeeping.entity.HoneyProduction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface HoneyProductionRepository extends JpaRepository<HoneyProduction, UUID> {
    List<HoneyProduction> findByBeehiveId(UUID beehiveId);
}
