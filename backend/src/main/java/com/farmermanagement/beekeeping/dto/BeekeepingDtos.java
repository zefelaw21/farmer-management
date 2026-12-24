package com.farmermanagement.beekeeping.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class BeekeepingDtos {

    private BeekeepingDtos() {
    }

    public record BeehiveRequest(
            @Size(max = 80) String hiveType,
            @NotNull @Min(1) Long quantity,
            @Size(max = 50) String condition,
            @DecimalMin("0.00") BigDecimal unitValue,
            @DecimalMin("0.00") BigDecimal totalValue,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record BeehiveResponse(
            UUID id, UUID farmerId, String hiveType, Long quantity, String condition,
            BigDecimal unitValue, BigDecimal totalValue, String photoUrl, LocalDateTime registeredAt
    ) {
    }

    public record BeehiveEventRequest(
            @NotBlank @Size(max = 50) String eventType,
            @NotNull @Min(1) Long quantity,
            @NotNull LocalDate eventDate,
            String description
    ) {
    }

    public record BeehiveEventResponse(
            UUID id, UUID beehiveId, String eventType, Long quantity, LocalDate eventDate, String description
    ) {
    }

    public record HoneyProductionRequest(
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            @Size(max = 30) String unit,
            @NotNull LocalDate productionDate,
            @DecimalMin("0.00") BigDecimal estimatedValue
    ) {
    }

    public record HoneyProductionResponse(
            UUID id, UUID beehiveId, BigDecimal quantity, String unit, LocalDate productionDate, BigDecimal estimatedValue
    ) {
    }
}
