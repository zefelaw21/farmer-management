package com.farmermanagement.bank.repository;

import com.farmermanagement.bank.entity.BankOfficerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BankOfficerProfileRepository extends JpaRepository<BankOfficerProfile, UUID> {
    Optional<BankOfficerProfile> findByUserIdAndIsActiveTrue(UUID userId);
    List<BankOfficerProfile> findByUserId(UUID userId);
    List<BankOfficerProfile> findByBankId(UUID bankId);
    List<BankOfficerProfile> findByBranchId(UUID branchId);
    List<BankOfficerProfile> findByBranchIdAndIsActiveTrue(UUID branchId);
}
