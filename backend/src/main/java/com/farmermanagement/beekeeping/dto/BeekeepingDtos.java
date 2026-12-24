package com.farmermanagement.beekeeping.dto;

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
            @NotNull Long quantity,
            @Size(max = 50) String condition,
            BigDecimal unitValue,
            BigDecimal totalValue,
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
            @NotNull Long quantity,
            @NotNull LocalDate eventDate,
            String description
    ) {
    }

    public record BeehiveEventResponse(
            UUID id, UUID beehiveId, String eventType, Long quantity, LocalDate eventDate, String description
    ) {
    }

    public record HoneyProductionRequest(
            @NotNull BigDecimal quantity,
            @Size(max = 30) String unit,
            @NotNull LocalDate productionDate,
            BigDecimal estimatedValue
    ) {
    }

    public record HoneyProductionResponse(
            UUID id, UUID beehiveId, BigDecimal quantity, String unit, LocalDate productionDate, BigDecimal estimatedValue
    ) {
    }
}
