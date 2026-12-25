package com.farmermanagement.loan.repository;

import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<Loan, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Loan l WHERE l.id = :id")
    Optional<Loan> findByIdForUpdate(@Param("id") UUID id);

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
