package com.farmermanagement.bank.repository;

import com.farmermanagement.bank.entity.BankBranch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BankBranchRepository extends JpaRepository<BankBranch, UUID> {
    List<BankBranch> findByBankId(UUID bankId);
    List<BankBranch> findByBankIdAndIsActiveTrue(UUID bankId);
    boolean existsByBankIdAndBranchCode(UUID bankId, String branchCode);
}
