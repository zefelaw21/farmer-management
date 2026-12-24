package com.farmermanagement.repayment.repository;

import com.farmermanagement.repayment.entity.Repayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface RepaymentRepository extends JpaRepository<Repayment, UUID> {
    List<Repayment> findByLoanIdOrderByPaymentDateDesc(UUID loanId);
    List<Repayment> findByReceivedAtBranchIdOrderByPaymentDateDesc(UUID branchId);
    List<Repayment> findByLoanBankIdOrderByPaymentDateDesc(UUID bankId);
    long countByReceivedAtBranchId(UUID branchId);
}
