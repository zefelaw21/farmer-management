package com.farmermanagement.loan.repository;

import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, UUID> {
    List<LoanApplication> findByBankIdOrderByApplicationDateDesc(UUID bankId);
    List<LoanApplication> findByBankIdAndStatusOrderByApplicationDateDesc(UUID bankId, LoanApplicationStatus status);
    List<LoanApplication> findByBranchIdOrderByApplicationDateDesc(UUID branchId);
    List<LoanApplication> findByFarmerIdOrderByApplicationDateDesc(UUID farmerId);
    List<LoanApplication> findByFarmerIdAndBankIdOrderByApplicationDateDesc(UUID farmerId, UUID bankId);
    long countByBankIdAndStatus(UUID bankId, LoanApplicationStatus status);
    long countByBranchId(UUID branchId);
}
