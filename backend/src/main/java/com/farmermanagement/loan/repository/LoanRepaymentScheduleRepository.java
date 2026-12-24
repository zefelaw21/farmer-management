package com.farmermanagement.loan.repository;

import com.farmermanagement.loan.entity.InstallmentStatus;
import com.farmermanagement.loan.entity.LoanRepaymentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LoanRepaymentScheduleRepository extends JpaRepository<LoanRepaymentSchedule, UUID> {
    List<LoanRepaymentSchedule> findByLoanIdOrderByInstallmentNumberAsc(UUID loanId);
    List<LoanRepaymentSchedule> findByLoanIdAndStatusInOrderByInstallmentNumberAsc(
            UUID loanId, List<InstallmentStatus> statuses);
}
