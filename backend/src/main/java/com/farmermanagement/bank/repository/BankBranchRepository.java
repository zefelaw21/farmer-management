package com.farmermanagement.bank.repository;

import com.farmermanagement.bank.entity.BankBranch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BankBranchRepository extends JpaRepository<BankBranch, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BankBranch b WHERE b.id = :id")
    Optional<BankBranch> findByIdForUpdate(@Param("id") UUID id);

    List<BankBranch> findByBankId(UUID bankId);
    List<BankBranch> findByBankIdAndIsActiveTrue(UUID bankId);
    boolean existsByBankIdAndBranchCode(UUID bankId, String branchCode);
}
