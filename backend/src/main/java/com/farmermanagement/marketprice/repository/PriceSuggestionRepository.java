package com.farmermanagement.marketprice.repository;

import com.farmermanagement.marketprice.entity.PriceSuggestion;
import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PriceSuggestionRepository extends JpaRepository<PriceSuggestion, UUID> {
    List<PriceSuggestion> findByStatus(PriceSuggestionStatus status);
    List<PriceSuggestion> findBySuggestedById(UUID userId);
}
