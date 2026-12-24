package com.farmermanagement.collateral.dto;

import com.farmermanagement.collateral.entity.CollateralAssetType;
import com.farmermanagement.collateral.entity.CollateralStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public final class CollateralDtos {

    private CollateralDtos() {
    }

    public record RegisterCollateralRequest(
            @NotNull CollateralAssetType assetType,
            @NotNull UUID assetId,
            @DecimalMin("0.00") BigDecimal estimatedValue,
            @DecimalMin("0.00") BigDecimal currentValue,
            @Size(max = 500) String photoUrl
    ) {
    }

    public record UpdateCollateralValueRequest(
            @NotNull @DecimalMin("0.01") BigDecimal newValue,
            String reason
    ) {
    }

    public record CollateralAssetResponse(
            UUID id,
            UUID farmerId,
            CollateralAssetType assetType,
            UUID landPlotId,
            UUID livestockId,
            UUID beehiveId,
            UUID houseId,
            UUID otherAssetId,
            BigDecimal estimatedValue,
            BigDecimal currentValue,
            CollateralStatus status,
            String photoUrl,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record FarmerPropertyCollateralOption(
            UUID collateralAssetId,
            CollateralAssetType assetType,
            UUID sourceAssetId,
            String label,
            BigDecimal estimatedValue,
            BigDecimal currentValue,
            CollateralStatus status,
            String photoUrl,
            boolean registered
    ) {
    }

    public record CollateralValueHistoryResponse(
            UUID id,
            UUID collateralAssetId,
            BigDecimal oldValue,
            BigDecimal newValue,
            UUID changedBy,
            LocalDateTime changeDate,
            String reason
    ) {
    }
}
