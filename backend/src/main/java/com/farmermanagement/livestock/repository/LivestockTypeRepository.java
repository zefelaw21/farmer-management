package com.farmermanagement.livestock.repository;

import com.farmermanagement.livestock.entity.LivestockType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface LivestockTypeRepository extends JpaRepository<LivestockType, UUID> {
    Optional<LivestockType> findByNameIgnoreCase(String name);
}
