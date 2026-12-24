package com.farmermanagement.loan.dto;

import com.farmermanagement.collateral.dto.CollateralDtos.CollateralAssetResponse;
import com.farmermanagement.collateral.entity.CollateralAssetType;
import com.farmermanagement.farmer.dto.FarmerDtos.BankFarmerLookupResponse;
import com.farmermanagement.loan.entity.InstallmentStatus;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.entity.LoanCollateralStatus;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.collateral.entity.CollateralAssetType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class LoanDtos {

    private LoanDtos() {
    }

    public record BankFarmerSearchResponse(
            BankFarmerLookupResponse lookup,
            List<CollateralAssetResponse> collaterals
    ) {
    }

    public record SubmitLoanApplicationRequest(
            @NotNull UUID farmerId,
            UUID branchId,
            @NotNull @DecimalMin("0.01") BigDecimal requestedAmount,
            String purpose
    ) {
    }

    public record RejectLoanApplicationRequest(
            @NotBlank String rejectionReason
    ) {
    }

    public record LoanApplicationResponse(
            UUID id,
            UUID farmerId,
            String farmerFullName,
            UUID bankId,
            String bankName,
            UUID branchId,
            String branchName,
            BigDecimal requestedAmount,
            String purpose,
            LocalDate applicationDate,
            LoanApplicationStatus status,
            UUID reviewedBy,
            LocalDateTime reviewedAt,
            String rejectionReason
    ) {
    }

    public record LoanCollateralLockRequest(
            UUID collateralAssetId,
            CollateralAssetType assetType,
            UUID sourceAssetId,
            @DecimalMin("0.01") BigDecimal lockedValue,
            @Min(1) Long lockedQuantity
    ) {
        public LoanCollateralLockRequest(UUID collateralAssetId, BigDecimal lockedValue, Long lockedQuantity) {
            this(collateralAssetId, null, null, lockedValue, lockedQuantity);
        }
    }

    public record CreateLoanRequest(
            @NotNull UUID applicationId,
            @NotNull @DecimalMin("0.01") BigDecimal approvedAmount,
            @NotNull @DecimalMin("0.0000") BigDecimal interestRate,
            @NotNull @Min(1) Integer loanTermMonths,
            LocalDate disbursementDate,
            @Valid List<LoanCollateralLockRequest> collaterals
    ) {
    }

    public record LoanScheduleResponse(
            UUID id,
            UUID loanId,
            Integer installmentNumber,
            LocalDate dueDate,
            BigDecimal principalAmount,
            BigDecimal interestAmount,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            InstallmentStatus status
    ) {
    }

    public record LoanCollateralResponse(
            UUID id,
            UUID loanId,
            UUID collateralAssetId,
            CollateralAssetType assetType,
            BigDecimal lockedValue,
            Long lockedQuantity,
            LocalDateTime lockedAt,
            LocalDateTime releasedAt,
            LoanCollateralStatus status
    ) {
    }

    public record LoanResponse(
            UUID id,
            UUID applicationId,
            UUID farmerId,
            String farmerFullName,
            UUID bankId,
            String bankName,
            UUID originatingBranchId,
            String originatingBranchName,
            BigDecimal approvedAmount,
            BigDecimal interestRate,
            Integer loanTermMonths,
            LocalDate disbursementDate,
            LocalDate dueDate,
            BigDecimal totalPayable,
            BigDecimal paidAmount,
            BigDecimal outstandingBalance,
            LoanStatus status,
            UUID approvedBy,
            LocalDateTime createdAt,
            List<LoanScheduleResponse> schedules,
            List<LoanCollateralResponse> collaterals
    ) {
    }
}
