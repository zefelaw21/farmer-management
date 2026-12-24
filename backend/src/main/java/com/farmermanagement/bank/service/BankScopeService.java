package com.farmermanagement.bank.service;

import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BankScopeService {

    private final SecurityUtils securityUtils;
    private final BankRepository bankRepository;
    private final BankBranchRepository branchRepository;
    private final BankOfficerProfileRepository officerProfileRepository;

    public Bank requireBank(UUID bankId) {
        return bankRepository.findById(bankId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank not found: " + bankId));
    }

    public Bank requireActiveBank(UUID bankId) {
        Bank bank = requireBank(bankId);
        if (!Boolean.TRUE.equals(bank.getIsActive())) {
            throw new BusinessRuleException("Bank is inactive: " + bankId);
        }
        return bank;
    }

    public BankBranch requireBranch(UUID branchId) {
        return branchRepository.findById(branchId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank branch not found: " + branchId));
    }

    public BankBranch requireActiveBranch(UUID branchId) {
        BankBranch branch = requireBranch(branchId);
        if (!Boolean.TRUE.equals(branch.getIsActive())) {
            throw new BusinessRuleException("Bank branch is inactive: " + branchId);
        }
        if (!Boolean.TRUE.equals(branch.getBank().getIsActive())) {
            throw new BusinessRuleException("Parent bank is inactive for branch: " + branchId);
        }
        return branch;
    }

    public BankOfficerProfile requireCurrentOfficer() {
        UUID userId = securityUtils.currentUserId();
        BankOfficerProfile profile = officerProfileRepository.findByUserIdAndIsActiveTrue(userId)
                .orElseThrow(() -> new ForbiddenOperationException("Current user has no active bank officer profile"));
        if (!Boolean.TRUE.equals(profile.getBank().getIsActive())) {
            throw new ForbiddenOperationException("Assigned bank is inactive");
        }
        if (!Boolean.TRUE.equals(profile.getBranch().getIsActive())) {
            throw new ForbiddenOperationException("Assigned bank branch is inactive");
        }
        return profile;
    }

    public boolean isSuperAdmin() {
        return securityUtils.hasRole(RoleName.SUPER_ADMIN);
    }

    public boolean isBankSuperOfficer() {
        return securityUtils.hasRole(RoleName.BANK_SUPER_OFFICER);
    }

    public void assertCanAccessBank(UUID bankId) {
        if (isSuperAdmin()) {
            return;
        }
        BankOfficerProfile officer = requireCurrentOfficer();
        if (!officer.getBank().getId().equals(bankId)) {
            throw new ForbiddenOperationException("Access denied: resource belongs to another bank");
        }
    }

    public void assertCanManageBank(UUID bankId) {
        if (isSuperAdmin()) {
            return;
        }
        BankOfficerProfile officer = requireCurrentOfficer();
        if (!officer.getBank().getId().equals(bankId)) {
            throw new ForbiddenOperationException("Access denied: resource belongs to another bank");
        }
        if (!isBankSuperOfficer() || officer.getOfficerType() != BankOfficerType.SUPER_OFFICER) {
            throw new ForbiddenOperationException("Only Super Admin or Bank Super Officer of this bank can perform this action");
        }
    }

    public void assertCanOperateOnBranch(UUID bankId, UUID branchId) {
        if (isSuperAdmin()) {
            return;
        }
        BankOfficerProfile officer = requireCurrentOfficer();
        if (!officer.getBank().getId().equals(bankId)) {
            throw new ForbiddenOperationException("Access denied: resource belongs to another bank");
        }
        if (officer.getOfficerType() == BankOfficerType.SUB_OFFICER
                && (officer.getBranch() == null || !officer.getBranch().getId().equals(branchId))) {
            throw new ForbiddenOperationException("Sub-officer can perform this action only for their assigned branch");
        }
    }
}
