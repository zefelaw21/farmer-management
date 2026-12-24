package com.farmermanagement.family.dto;

import com.farmermanagement.farmer.entity.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class FamilyDtos {

    private FamilyDtos() {
    }

    public record FamilyMemberRequest(
            @NotBlank @Size(max = 150) String fullName,
            Gender gender,
            LocalDate dateOfBirth,
            @Size(max = 50) String relationship,
            @Size(max = 20) String phoneNumber,
            Boolean isAlive,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record FamilyMemberResponse(
            UUID id,
            UUID farmerId,
            String fullName,
            Gender gender,
            LocalDate dateOfBirth,
            String relationship,
            String phoneNumber,
            Boolean isAlive,
            String photoUrl,
            LocalDateTime createdAt
    ) {
    }

    public record FamilyEventRequest(
            @NotBlank @Size(max = 50) String eventType,
            @NotNull LocalDate eventDate,
            String description,
            Boolean removeRecord
    ) {
        public FamilyEventRequest(String eventType, LocalDate eventDate, String description) {
            this(eventType, eventDate, description, null);
        }
    }

    public record FamilyEventResponse(
            UUID id,
            UUID familyMemberId,
            String eventType,
            LocalDate eventDate,
            String description,
            UUID recordedBy
    ) {
    }
}
