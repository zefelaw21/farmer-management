package com.farmermanagement.land.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class LandDtos {

    private LandDtos() {
    }

    public record LandPlotRequest(
            @Size(max = 120) String landName,
            @NotNull @DecimalMin("0.01") BigDecimal areaSize,
            @NotBlank @Size(max = 30) String areaUnit,
            BigDecimal latitude,
            BigDecimal longitude,
            String locationDescription,
            @Size(max = 50) String ownershipType,
            @Size(max = 50) String currentStatus,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record LandPlotResponse(
            UUID id, UUID farmerId, String landName, BigDecimal areaSize, String areaUnit,
            BigDecimal latitude, BigDecimal longitude, String locationDescription,
            String ownershipType, String currentStatus, String photoUrl, LocalDateTime registeredAt
    ) {
    }

    public record LandCropRequest(
            @NotBlank @Size(max = 100) String cropName,
            @Size(max = 50) String season,
            LocalDate startDate,
            LocalDate endDate
    ) {
    }

    public record LandCropResponse(
            UUID id, UUID landPlotId, String cropName, String season, LocalDate startDate, LocalDate endDate
    ) {
    }

    public record LandDocumentRequest(
            @Size(max = 80) String documentType,
            @NotBlank @Size(max = 500) String filePath
    ) {
    }

    public record LandDocumentResponse(
            UUID id, UUID landPlotId, String documentType, String filePath, LocalDateTime uploadedAt
    ) {
    }

    public record LandEventRequest(
            @NotBlank @Size(max = 50) String eventType,
            LocalDate eventDate,
            String reason,
            Boolean removeRecord
    ) {
    }
}
