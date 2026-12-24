package com.farmermanagement.collateral.repository;

import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollateralAssetRepository extends JpaRepository<CollateralAsset, UUID> {
    List<CollateralAsset> findByFarmerId(UUID farmerId);
    List<CollateralAsset> findByFarmerIdAndStatus(UUID farmerId, CollateralStatus status);
    Optional<CollateralAsset> findByLandPlotId(UUID landPlotId);
    Optional<CollateralAsset> findByLivestockId(UUID livestockId);
    Optional<CollateralAsset> findByBeehiveId(UUID beehiveId);
    Optional<CollateralAsset> findByHouseId(UUID houseId);
    Optional<CollateralAsset> findByOtherAssetId(UUID otherAssetId);
}
