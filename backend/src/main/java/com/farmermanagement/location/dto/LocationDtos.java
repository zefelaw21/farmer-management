package com.farmermanagement.location.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class LocationDtos {

    private LocationDtos() {
    }

    public record CreateRegionRequest(@NotBlank @Size(max = 120) String name) {
    }

    public record RegionResponse(UUID id, String name, LocalDateTime createdAt) {
    }

    public record CreateZoneRequest(@NotBlank @Size(max = 120) String name, @NotNull UUID regionId) {
    }

    public record ZoneResponse(UUID id, String name, UUID regionId, String regionName) {
    }

    public record CreateWoredaRequest(@NotBlank @Size(max = 120) String name, @NotNull UUID zoneId) {
    }

    public record WoredaResponse(UUID id, String name, UUID zoneId, String zoneName) {
    }

    public record CreateKebeleRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 50) String kebeleCode,
            @NotNull UUID woredaId
    ) {
    }

    public record KebeleResponse(
            UUID id,
            String name,
            String kebeleCode,
            UUID woredaId,
            String woredaName,
            UUID currentDaUserId,
            LocalDateTime createdAt
    ) {
    }

    public record AssignDaRequest(
            @NotNull UUID daUserId,
            @NotNull UUID kebeleId,
            LocalDate startDate
    ) {
    }

    public record DaAssignmentResponse(
            UUID id,
            UUID daUserId,
            String daFullName,
            UUID kebeleId,
            String kebeleCode,
            UUID assignedBy,
            LocalDate startDate,
            LocalDate endDate,
            Boolean isCurrent
    ) {
    }
}
