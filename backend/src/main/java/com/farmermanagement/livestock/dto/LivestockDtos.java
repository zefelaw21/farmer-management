package com.farmermanagement.livestock.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class LivestockDtos {

    private LivestockDtos() {
    }

    public record LivestockTypeRequest(@NotBlank @Size(max = 100) String name, @Size(max = 80) String category) {
    }

    public record LivestockTypeResponse(UUID id, String name, String category) {
    }

    public record LivestockRequest(
            @NotNull UUID livestockTypeId,
            @Size(max = 100) String breed,
            @Size(max = 80) String purpose,
            @NotNull Long quantity,
            @Size(max = 50) String condition,
            BigDecimal unitValue,
            BigDecimal totalValue,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record LivestockResponse(
            UUID id, UUID farmerId, UUID livestockTypeId, String livestockTypeName,
            String breed, String purpose, Long quantity, String condition,
            BigDecimal unitValue, BigDecimal totalValue, String photoUrl, LocalDateTime registeredAt
    ) {
    }

    public record LivestockEventRequest(
            @NotBlank @Size(max = 50) String eventType,
            @NotNull Long quantity,
            @NotNull LocalDate eventDate,
            BigDecimal unitValue,
            String description
    ) {
    }

    public record LivestockEventResponse(
            UUID id, UUID livestockId, String eventType, Long quantity,
            LocalDate eventDate, BigDecimal unitValue, String description, UUID recordedBy
    ) {
    }

    public record LivestockProductRequest(
            @NotBlank @Size(max = 100) String productType,
            @NotNull BigDecimal quantity,
            @Size(max = 30) String unit
    ) {
    }

    public record LivestockProductResponse(
            UUID id, UUID livestockId, String productType, BigDecimal quantity, String unit, LocalDateTime recordedAt
    ) {
    }
}
