package com.farmermanagement.marketprice.repository;

import com.farmermanagement.marketprice.entity.MarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, UUID> {
    List<MarketPrice> findByRegionId(UUID regionId);
    List<MarketPrice> findByWoredaId(UUID woredaId);
}
