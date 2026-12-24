package com.farmermanagement.farmer.repository;

import com.farmermanagement.farmer.entity.FarmerHouse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FarmerHouseRepository extends JpaRepository<FarmerHouse, UUID> {
    List<FarmerHouse> findByFarmerId(UUID farmerId);
}
