package com.farmermanagement.bank.dto;

import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.bank.entity.BankOfficerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class BankDtos {

    private BankDtos() {
    }

    public record CreateBankRequest(
            @NotBlank @Size(max = 150) String bankName,
            @Size(max = 50) String bankCode,
            String address,
            @Size(max = 20) String phoneNumber
    ) {
    }

    public record UpdateBankRequest(
            @NotBlank @Size(max = 150) String bankName,
            @Size(max = 50) String bankCode,
            String address,
            @Size(max = 20) String phoneNumber
    ) {
    }

    public record BankResponse(
            UUID id,
            String bankName,
            String bankCode,
            String address,
            String phoneNumber,
            Boolean isActive
    ) {
    }

    public record CreateBranchRequest(
            @NotBlank @Size(max = 150) String branchName,
            @Size(max = 50) String branchCode,
            String address,
            @Size(max = 20) String phoneNumber
    ) {
    }

    public record UpdateBranchRequest(
            @NotBlank @Size(max = 150) String branchName,
            @Size(max = 50) String branchCode,
            String address,
            @Size(max = 20) String phoneNumber
    ) {
    }

    public record BranchResponse(
            UUID id,
            UUID bankId,
            String bankName,
            String branchName,
            String branchCode,
            String address,
            String phoneNumber,
            Boolean isActive
    ) {
    }

    public record AssignOfficerRequest(
            @NotNull UUID userId,
            @NotNull UUID bankId,
            @NotNull UUID branchId,
            @NotNull BankOfficerType officerType
    ) {
    }

    public record UpdateActiveStatusRequest(
            @NotNull Boolean isActive
    ) {
    }

    public record BankOfficerResponse(
            UUID id,
            UUID userId,
            String fullName,
            String username,
            String phoneNumber,
            String email,
            String profilePhoto,
            UUID bankId,
            String bankName,
            UUID branchId,
            String branchName,
            BankOfficerType officerType,
            Boolean isActive
    ) {
    }

    public record AvailableBankOfficerCandidateResponse(
            UUID id,
            String fullName,
            String username,
            String phoneNumber,
            String email,
            RoleName role
    ) {
    }

    public record BankPortfolioReportResponse(
            UUID bankId,
            String bankName,
            long totalBranches,
            long totalActiveOfficers,
            long pendingApplications,
            long approvedApplications,
            long rejectedApplications,
            long activeLoans,
            long paidLoans,
            long defaultedLoans,
            BigDecimal totalDisbursedAmount,
            BigDecimal totalPayableAmount,
            BigDecimal totalPaidAmount,
            BigDecimal totalOutstandingBalance
    ) {
    }

    public record BranchLoanReportResponse(
            UUID branchId,
            String branchName,
            String branchCode,
            long totalApplications,
            long originatingLoansCount,
            long activeLoansCount,
            BigDecimal totalDisbursedAmount,
            BigDecimal totalOutstandingBalance,
            long repaymentsReceivedCount,
            BigDecimal totalRepaymentsReceivedAmount
    ) {
    }

    public record BankBranchesReportResponse(
            UUID bankId,
            String bankName,
            List<BranchLoanReportResponse> branches
    ) {
    }

    public record BranchWithBankReportResponse(
            UUID bankId,
            String bankName,
            String bankCode,
            UUID branchId,
            String branchName,
            String branchCode,
            long totalApplications,
            long originatingLoansCount,
            long activeLoansCount,
            BigDecimal totalDisbursedAmount,
            BigDecimal totalOutstandingBalance,
            long repaymentsReceivedCount,
            BigDecimal totalRepaymentsReceivedAmount
    ) {
    }

    public record AllBanksOverviewResponse(
            BankPortfolioReportResponse totals,
            List<BankPortfolioReportResponse> banks,
            List<BranchWithBankReportResponse> branches
    ) {
    }
}
