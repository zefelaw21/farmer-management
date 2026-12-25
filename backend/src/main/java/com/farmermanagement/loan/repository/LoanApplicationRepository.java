package com.farmermanagement.loan.repository;

import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM LoanApplication a WHERE a.id = :id")
    Optional<LoanApplication> findByIdForUpdate(@Param("id") UUID id);

    List<LoanApplication> findByBankIdOrderByApplicationDateDesc(UUID bankId);
    List<LoanApplication> findByBankIdAndStatusOrderByApplicationDateDesc(UUID bankId, LoanApplicationStatus status);
    List<LoanApplication> findByBranchIdOrderByApplicationDateDesc(UUID branchId);
    List<LoanApplication> findByFarmerIdOrderByApplicationDateDesc(UUID farmerId);
    List<LoanApplication> findByFarmerIdAndBankIdOrderByApplicationDateDesc(UUID farmerId, UUID bankId);
    long countByBankIdAndStatus(UUID bankId, LoanApplicationStatus status);
    long countByBranchId(UUID branchId);
}
