package com.farmermanagement.collateral.repository;

import com.farmermanagement.collateral.entity.CollateralValueHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CollateralValueHistoryRepository extends JpaRepository<CollateralValueHistory, UUID> {
    List<CollateralValueHistory> findByCollateralAssetIdOrderByChangeDateDesc(UUID collateralAssetId);
}
