package com.farmermanagement.repayment.dto;

import com.farmermanagement.loan.entity.LoanStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class RepaymentDtos {

    private RepaymentDtos() {
    }

    public record RecordRepaymentRequest(
            @NotNull UUID loanId,
            UUID receivedAtBranchId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            LocalDateTime paymentDate,
            @Size(max = 50) String paymentMethod,
            @Size(max = 100) String referenceNumber,
            String notes
    ) {
    }

    public record RepaymentAllocationResponse(
            UUID id,
            UUID repaymentId,
            UUID scheduleId,
            Integer installmentNumber,
            BigDecimal allocatedAmount
    ) {
    }

    public record RepaymentResponse(
            UUID id,
            UUID loanId,
            UUID bankId,
            UUID originatingBranchId,
            UUID receivedAtBranchId,
            String receivedAtBranchName,
            boolean crossBranchRepayment,
            UUID acceptedBy,
            BigDecimal amount,
            LocalDateTime paymentDate,
            String paymentMethod,
            String referenceNumber,
            String notes,
            LocalDateTime createdAt,
            BigDecimal updatedLoanPaidAmount,
            BigDecimal updatedLoanOutstandingBalance,
            LoanStatus updatedLoanStatus,
            boolean collateralReleased,
            List<RepaymentAllocationResponse> allocations
    ) {
    }
}
