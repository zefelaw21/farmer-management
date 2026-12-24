package com.farmermanagement.loan.repository;

import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<Loan, UUID> {
    boolean existsByApplicationId(UUID applicationId);
    boolean existsByFarmerIdAndStatus(UUID farmerId, LoanStatus status);
    List<Loan> findByBankIdOrderByCreatedAtDesc(UUID bankId);
    List<Loan> findByBankIdAndStatusOrderByCreatedAtDesc(UUID bankId, LoanStatus status);
    List<Loan> findByOriginatingBranchIdOrderByCreatedAtDesc(UUID branchId);
    List<Loan> findByFarmerIdAndBankIdOrderByCreatedAtDesc(UUID farmerId, UUID bankId);
    List<Loan> findByFarmerIdOrderByCreatedAtDesc(UUID farmerId);
    long countByBankIdAndStatus(UUID bankId, LoanStatus status);
    long countByStatus(LoanStatus status);
    List<Loan> findByStatus(LoanStatus status);
}
