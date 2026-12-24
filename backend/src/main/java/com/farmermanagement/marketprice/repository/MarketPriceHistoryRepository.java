package com.farmermanagement.marketprice.repository;

import com.farmermanagement.marketprice.entity.MarketPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface MarketPriceHistoryRepository extends JpaRepository<MarketPriceHistory, UUID> {
    List<MarketPriceHistory> findByMarketPriceIdOrderByChangedAtDesc(UUID marketPriceId);
}
