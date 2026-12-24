package com.farmermanagement.livestock.repository;

import com.farmermanagement.livestock.entity.Livestock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LivestockRepository extends JpaRepository<Livestock, UUID> {
    List<Livestock> findByFarmerId(UUID farmerId);
}
