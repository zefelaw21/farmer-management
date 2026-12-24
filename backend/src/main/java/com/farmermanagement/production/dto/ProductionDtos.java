package com.farmermanagement.production.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class ProductionDtos {

    private ProductionDtos() {
    }

    public record ProductionRecordRequest(
            UUID landPlotId,
            UUID livestockId,
            UUID beehiveId,
            @NotBlank @Size(max = 120) String productName,
            @Size(max = 80) String productionType,
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            @NotBlank @Size(max = 30) String unit,
            @NotNull LocalDate productionDate,
            @Size(max = 50) String season,
            @DecimalMin("0.00") BigDecimal totalCost,
            @DecimalMin("0.00") BigDecimal totalRevenue,
            BigDecimal profit,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record ProductionRecordResponse(
            UUID id, UUID farmerId, UUID landPlotId, UUID livestockId, UUID beehiveId,
            String productName, String productionType, BigDecimal quantity, String unit,
            LocalDate productionDate, String season, BigDecimal totalCost,
            BigDecimal totalRevenue, BigDecimal profit, String photoUrl, UUID recordedBy, LocalDateTime createdAt
    ) {
    }
}
