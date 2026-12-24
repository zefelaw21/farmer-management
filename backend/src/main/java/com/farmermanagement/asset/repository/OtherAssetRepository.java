package com.farmermanagement.asset.repository;

import com.farmermanagement.asset.entity.OtherAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface OtherAssetRepository extends JpaRepository<OtherAsset, UUID> {
    List<OtherAsset> findByFarmerId(UUID farmerId);
}
