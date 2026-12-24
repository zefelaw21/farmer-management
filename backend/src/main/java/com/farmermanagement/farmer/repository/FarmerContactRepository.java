package com.farmermanagement.farmer.repository;

import com.farmermanagement.farmer.entity.FarmerContact;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FarmerContactRepository extends JpaRepository<FarmerContact, UUID> {
    List<FarmerContact> findByFarmerId(UUID farmerId);
}
