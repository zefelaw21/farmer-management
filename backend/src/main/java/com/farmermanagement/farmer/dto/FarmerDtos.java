package com.farmermanagement.farmer.dto;

import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.entity.Gender;
import com.farmermanagement.farmer.entity.MaritalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class FarmerDtos {

    private FarmerDtos() {
    }

    public record CreateFarmerRequest(
            @NotBlank @Size(max = 100) String firstName,
            @Size(max = 100) String middleName,
            @Size(max = 100) String lastName,
            Gender gender,
            LocalDate dateOfBirth,
            MaritalStatus maritalStatus,
            @Size(max = 80) String educationLevel,
            @Size(max = 100) String occupation,
            @Size(max = 20) String primaryPhone,
            LocalDate registrationDate,
            @NotNull UUID currentKebeleId,
            @Size(max = 500) String profilePhoto,
            @Size(max = 500) String idCardPhoto
    ) {
    }

    public record UpdateFarmerRequest(
            @NotBlank @Size(max = 100) String firstName,
            @Size(max = 100) String middleName,
            @Size(max = 100) String lastName,
            Gender gender,
            LocalDate dateOfBirth,
            MaritalStatus maritalStatus,
            @Size(max = 80) String educationLevel,
            @Size(max = 100) String occupation,
            @Size(max = 20) String primaryPhone,
            @Size(max = 500) String profilePhoto,
            @Size(max = 500) String idCardPhoto
    ) {
    }

    public record FarmerContactRequest(
            @NotBlank @Size(max = 20) String phoneNumber,
            @Size(max = 150) String contactOwnerName,
            @Size(max = 50) String relationship,
            Boolean isPrimary
    ) {
    }

    public record FarmerContactResponse(
            UUID id,
            UUID farmerId,
            String phoneNumber,
            String contactOwnerName,
            String relationship,
            Boolean isPrimary
    ) {
    }

    public record FarmerHouseRequest(
            @Size(max = 80) String houseType,
            @Size(max = 50) String ownershipStatus,
            String description,
            BigDecimal estimatedValue,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record FarmerHouseResponse(
            UUID id,
            UUID farmerId,
            String houseType,
            String ownershipStatus,
            String description,
            BigDecimal estimatedValue,
            String photoUrl
    ) {
    }

    public record FarmerResponse(
            UUID id,
            String currentFarmerCode,
            String firstName,
            String middleName,
            String lastName,
            Gender gender,
            LocalDate dateOfBirth,
            MaritalStatus maritalStatus,
            String educationLevel,
            String occupation,
            String primaryPhone,
            LocalDate registrationDate,
            UUID currentKebeleId,
            String currentKebeleName,
            String currentKebeleCode,
            String profilePhoto,
            String idCardPhoto,
            FarmerStatus status,
            LocalDateTime deletedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record BankFarmerLookupResponse(
            boolean transferred,
            String searchedFarmerCode,
            FarmerIdentifierStatus identifierStatus,
            String message,
            FarmerResponse farmerProfile
    ) {
    }

    public record FarmerReadOnlyViewResponse(
            String farmerCode,
            String fullName,
            Gender gender,
            LocalDate dateOfBirth,
            String primaryPhone,
            String kebeleName,
            String kebeleCode,
            String profilePhoto,
            String idCardPhoto,
            FarmerStatus status,
            List<FarmerContactResponse> contacts,
            List<FarmerHouseResponse> houses
    ) {
    }

    public record RemoveWithReasonRequest(
            @Size(max = 60) String eventType,
            @NotBlank @Size(max = 500) String reason,
            LocalDate eventDate
    ) {
    }

    public record FarmerHistoryResponse(
            UUID id,
            UUID farmerId,
            String category,
            UUID entityId,
            String itemLabel,
            String eventType,
            String reason,
            LocalDate eventDate,
            String oldSummary,
            String newSummary,
            String recordedByName,
            LocalDateTime recordedAt
    ) {
    }
}
