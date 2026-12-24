package com.farmermanagement.location.repository;

import com.farmermanagement.location.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface RegionRepository extends JpaRepository<Region, UUID> {
    Optional<Region> findByNameIgnoreCase(String name);
}
