package com.farmermanagement.marketprice.dto;

import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class MarketDtos {

    private MarketDtos() {
    }

    public record CreateMarketPriceRequest(
            @NotBlank @Size(max = 120) String itemName,
            @Size(max = 80) String category,
            @NotBlank @Size(max = 30) String unit,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            @Size(max = 10) String currency,
            UUID regionId,
            UUID woredaId
    ) {
    }

    public record UpdateMarketPriceRequest(
            @NotNull @DecimalMin("0.01") BigDecimal newPrice,
            String reason
    ) {
    }

    public record MarketPriceResponse(
            UUID id,
            String itemName,
            String category,
            String unit,
            BigDecimal price,
            String currency,
            UUID regionId,
            UUID woredaId,
            UUID updatedBy,
            LocalDateTime updatedAt
    ) {
    }

    public record MarketPriceHistoryResponse(
            UUID id,
            UUID marketPriceId,
            BigDecimal oldPrice,
            BigDecimal newPrice,
            UUID changedBy,
            LocalDateTime changedAt,
            String reason
    ) {
    }

    public record CreatePriceSuggestionRequest(
            @NotBlank @Size(max = 120) String itemName,
            @Size(max = 80) String category,
            @NotBlank @Size(max = 30) String unit,
            @NotNull @DecimalMin("0.01") BigDecimal suggestedPrice,
            UUID kebeleId
    ) {
    }

    public record ReviewPriceSuggestionRequest(
            @NotNull PriceSuggestionStatus status,
            String adminComment
    ) {
    }

    public record PriceSuggestionResponse(
            UUID id,
            String itemName,
            String category,
            String unit,
            BigDecimal suggestedPrice,
            UUID suggestedBy,
            UUID kebeleId,
            PriceSuggestionStatus status,
            String adminComment,
            UUID reviewedBy,
            LocalDateTime createdAt,
            LocalDateTime reviewedAt
    ) {
    }

    public record AnalyzeMarketPriceRequest(
            UUID marketPriceId,
            @NotBlank @Size(max = 120) String itemName,
            @Size(max = 80) String category,
            @NotBlank @Size(max = 30) String unit,
            UUID regionId,
            UUID zoneId,
            UUID woredaId,
            BigDecimal currentPrice
    ) {
    }

    public record MarketAnalysisResponse(
            BigDecimal suggestedPrice,
            BigDecimal minEstimate,
            BigDecimal maxEstimate,
            String currency,
            String confidence,
            String analysisSummary,
            List<String> factors
    ) {
    }
}
