package com.farmermanagement.asset.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public final class OtherAssetDtos {

    private OtherAssetDtos() {
    }

    public record OtherAssetRequest(
            @NotBlank @Size(max = 120) String assetName,
            @Size(max = 80) String category,
            String description,
            @Min(1) Long quantity,
            @DecimalMin("0.00") BigDecimal estimatedValue,
            @Size(max = 50) String condition,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record OtherAssetResponse(
            UUID id, UUID farmerId, String assetName, String category, String description,
            Long quantity, BigDecimal estimatedValue, String condition, String photoUrl, LocalDateTime registeredAt
    ) {
    }

    public record OtherAssetPhotoRequest(@NotBlank @Size(max = 500) String photoPath) {
    }

    public record OtherAssetPhotoResponse(UUID id, UUID otherAssetId, String photoPath, LocalDateTime uploadedAt) {
    }
}
