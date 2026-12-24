package com.farmermanagement.farmer.repository;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FarmerRepository extends JpaRepository<Farmer, UUID> {
    List<Farmer> findByCurrentKebeleIdAndStatus(UUID kebeleId, FarmerStatus status);
    List<Farmer> findByStatus(FarmerStatus status);
}
