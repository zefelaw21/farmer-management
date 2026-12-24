package com.farmermanagement.livestock.repository;

import com.farmermanagement.livestock.entity.LivestockProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LivestockProductRepository extends JpaRepository<LivestockProduct, UUID> {
    List<LivestockProduct> findByLivestockId(UUID livestockId);
}
