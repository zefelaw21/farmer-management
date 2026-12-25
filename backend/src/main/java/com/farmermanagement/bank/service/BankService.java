package com.farmermanagement.bank.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.bank.dto.BankDtos.*;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BankService {

    private final BankRepository bankRepository;
    private final BankBranchRepository branchRepository;
    private final BankOfficerProfileRepository officerRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BankScopeService bankScopeService;
    private final AuditService auditService;

    @Transactional
    public BankResponse createBank(CreateBankRequest req) {
        String code = normalizeBlank(req.bankCode());
        if (code != null && bankRepository.existsByBankCode(code)) {
            throw new ConflictException("Bank code already exists: " + code);
        }
        Bank saved = bankRepository.save(Bank.builder()
                .bankName(req.bankName().trim())
                .bankCode(code)
                .address(req.address())
                .phoneNumber(req.phoneNumber())
                .isActive(true)
                .build());
        auditService.log("CREATE", "banks", saved.getId(), null,
                Map.of("bankName", saved.getBankName()));
        return toBankResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BankResponse> listBanks() {
        if (bankScopeService.isSuperAdmin()) {
            return bankRepository.findAll().stream().map(this::toBankResponse).toList();
        }
        BankOfficerProfile officer = bankScopeService.requireCurrentOfficer();
        return List.of(toBankResponse(officer.getBank()));
    }

    @Transactional(readOnly = true)
    public BankResponse getBank(UUID bankId) {
        bankScopeService.assertCanAccessBank(bankId);
        return toBankResponse(bankScopeService.requireBank(bankId));
    }

    @Transactional
    public BankResponse updateBank(UUID bankId, UpdateBankRequest req) {
        Bank bank = bankScopeService.requireBank(bankId);
        String code = normalizeBlank(req.bankCode());
        if (code != null && !code.equals(bank.getBankCode()) && bankRepository.existsByBankCode(code)) {
            throw new ConflictException("Bank code already exists: " + code);
        }
        String oldName = bank.getBankName();
        bank.setBankName(req.bankName().trim());
        bank.setBankCode(code);
        bank.setAddress(req.address());
        bank.setPhoneNumber(req.phoneNumber());
        Bank saved = bankRepository.save(bank);
        auditService.log("UPDATE", "banks", saved.getId(),
                Map.of("bankName", oldName), Map.of("bankName", saved.getBankName()));
        return toBankResponse(saved);
    }

    @Transactional
    public BankResponse updateBankStatus(UUID bankId, boolean isActive) {
        Bank bank = bankScopeService.requireBank(bankId);
        boolean oldActive = Boolean.TRUE.equals(bank.getIsActive());
        bank.setIsActive(isActive);
        Bank saved = bankRepository.save(bank);
        auditService.log("UPDATE_STATUS", "banks", saved.getId(),
                Map.of("isActive", oldActive), Map.of("isActive", isActive));
        return toBankResponse(saved);
    }

    @Transactional
    public BranchResponse createBranch(UUID bankId, CreateBranchRequest req) {
        bankScopeService.assertCanManageBank(bankId);
        Bank bank = bankScopeService.requireActiveBank(bankId);
        String code = normalizeBlank(req.branchCode());
        if (code != null && branchRepository.existsByBankIdAndBranchCode(bankId, code)) {
            throw new ConflictException("Branch code already exists for this bank: " + code);
        }
        BankBranch saved = branchRepository.save(BankBranch.builder()
                .bank(bank)
                .branchName(req.branchName().trim())
                .branchCode(code)
                .address(req.address())
                .phoneNumber(req.phoneNumber())
                .isActive(true)
                .build());
        auditService.log("CREATE", "bank_branches", saved.getId(), null,
                Map.of("bankId", bankId.toString(), "branchName", saved.getBranchName()));
        return toBranchResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> listBranches(UUID bankId) {
        bankScopeService.assertCanAccessBank(bankId);
        bankScopeService.requireBank(bankId);
        return branchRepository.findByBankId(bankId).stream()
                .map(this::toBranchResponse)
                .toList();
    }

    @Transactional
    public BranchResponse updateBranch(UUID branchId, UpdateBranchRequest req) {
        BankBranch branch = bankScopeService.requireBranch(branchId);
        bankScopeService.assertCanManageBank(branch.getBank().getId());
        String code = normalizeBlank(req.branchCode());
        if (code != null && !code.equals(branch.getBranchCode())
                && branchRepository.existsByBankIdAndBranchCode(branch.getBank().getId(), code)) {
            throw new ConflictException("Branch code already exists for this bank: " + code);
        }
        branch.setBranchName(req.branchName().trim());
        branch.setBranchCode(code);
        branch.setAddress(req.address());
        branch.setPhoneNumber(req.phoneNumber());
        BankBranch saved = branchRepository.save(branch);
        auditService.log("UPDATE", "bank_branches", saved.getId(), null,
                Map.of("branchName", saved.getBranchName()));
        return toBranchResponse(saved);
    }

    @Transactional
    public BranchResponse updateBranchStatus(UUID branchId, boolean isActive) {
        BankBranch branch = bankScopeService.requireBranch(branchId);
        bankScopeService.assertCanManageBank(branch.getBank().getId());
        if (!bankScopeService.isSuperAdmin()) {
            BankOfficerProfile current = bankScopeService.requireCurrentOfficer();
            if (current.getBranch() != null && current.getBranch().getId().equals(branchId)) {
                throw new BusinessRuleException("Bank Super Officer cannot deactivate or change status of their own assigned branch; only sub-branches can be deactivated");
            }
        }
        boolean oldActive = Boolean.TRUE.equals(branch.getIsActive());
        branch.setIsActive(isActive);
        BankBranch saved = branchRepository.save(branch);
        auditService.log("UPDATE_STATUS", "bank_branches", saved.getId(),
                Map.of("isActive", oldActive), Map.of("isActive", isActive));
        return toBranchResponse(saved);
    }

    @Transactional
    public BankOfficerResponse assignOfficer(AssignOfficerRequest req) {
        if (bankScopeService.isSuperAdmin()) {
            if (req.officerType() != BankOfficerType.SUPER_OFFICER) {
                throw new BusinessRuleException("Super Admin can only assign Bank Super Officers to a bank; Sub-Officers must be assigned to branches by the Bank Super Officer.");
            }
        } else if (req.officerType() != BankOfficerType.SUB_OFFICER) {
            throw new BusinessRuleException("Bank Super Officer can only assign Sub-Officers to branches.");
        }

        bankScopeService.assertCanManageBank(req.bankId());

        Bank bank = bankScopeService.requireActiveBank(req.bankId());
        BankBranch branch = bankScopeService.requireActiveBranch(req.branchId());
        if (!branch.getBank().getId().equals(bank.getId())) {
            throw new BusinessRuleException("Branch does not belong to the specified bank");
        }

        User user = userRepository.findByIdForUpdate(req.userId())
                .or(() -> userRepository.findById(req.userId()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + req.userId()));
        branchRepository.findByIdForUpdate(req.branchId());
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BusinessRuleException("Cannot assign an inactive user as a bank officer");
        }

        Set<RoleName> roles = userRoleRepository.findByUserId(user.getId()).stream()
                .map(ur -> ur.getRole().getName())
                .collect(Collectors.toSet());
        RoleName requiredRole = req.officerType() == BankOfficerType.SUPER_OFFICER
                ? RoleName.BANK_SUPER_OFFICER
                : RoleName.BANK_SUB_OFFICER;
        if (!roles.contains(requiredRole)) {
            throw new BusinessRuleException("User does not have required role: " + requiredRole);
        }

        officerRepository.findByUserIdAndIsActiveTrue(user.getId()).ifPresent(existing -> {
            throw new ConflictException("User already has an active bank officer profile: " + existing.getId());
        });

        if (req.officerType() == BankOfficerType.SUB_OFFICER) {
            boolean branchHasSubOfficer = officerRepository.findByBranchIdAndIsActiveTrue(branch.getId()).stream()
                    .anyMatch(existing -> existing.getOfficerType() == BankOfficerType.SUB_OFFICER);
            if (branchHasSubOfficer) {
                throw new ConflictException("Branch already has an active Bank Sub-Officer assigned: " + branch.getBranchName());
            }
        }

        BankOfficerProfile saved = officerRepository.save(BankOfficerProfile.builder()
                .user(user)
                .bank(bank)
                .branch(branch)
                .officerType(req.officerType())
                .isActive(true)
                .build());

        auditService.log("ASSIGN_BANK_OFFICER", "bank_officer_profiles", saved.getId(), null,
                Map.of("userId", user.getId().toString(),
                        "bankId", bank.getId().toString(),
                        "branchId", branch.getId().toString(),
                        "officerType", req.officerType().name()));
        return toOfficerResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AvailableBankOfficerCandidateResponse> listAvailableOfficerCandidates() {
        boolean superAdmin = bankScopeService.isSuperAdmin();
        if (!superAdmin) {
            BankOfficerProfile current = bankScopeService.requireCurrentOfficer();
            if (current.getOfficerType() != BankOfficerType.SUPER_OFFICER) {
                throw new BusinessRuleException("Only a Bank Super Officer can list available Sub-Officers");
            }
        }
        RoleName targetRole = superAdmin ? RoleName.BANK_SUPER_OFFICER : RoleName.BANK_SUB_OFFICER;
        Set<UUID> busyUserIds = officerRepository.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsActive()))
                .map(p -> p.getUser().getId())
                .collect(Collectors.toSet());

        return userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .filter(u -> !busyUserIds.contains(u.getId()))
                .filter(u -> userRoleRepository.findByUserId(u.getId()).stream()
                        .map(ur -> ur.getRole().getName())
                        .anyMatch(role -> role == targetRole))
                .map(u -> new AvailableBankOfficerCandidateResponse(
                        u.getId(), u.getFullName(), u.getUsername(), u.getPhoneNumber(), u.getEmail(), targetRole
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BankOfficerResponse> listOfficers(UUID bankId) {
        bankScopeService.assertCanAccessBank(bankId);
        bankScopeService.requireBank(bankId);
        return officerRepository.findByBankId(bankId).stream()
                .map(this::toOfficerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BankOfficerResponse myProfile() {
        return toOfficerResponse(bankScopeService.requireCurrentOfficer());
    }

    @Transactional
    public BankOfficerResponse updateOfficerStatus(UUID profileId, boolean isActive) {
        BankOfficerProfile profile = officerRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank officer profile not found: " + profileId));
        bankScopeService.assertCanManageBank(profile.getBank().getId());
        if (!bankScopeService.isSuperAdmin()) {
            BankOfficerProfile current = bankScopeService.requireCurrentOfficer();
            if (profile.getId().equals(current.getId())
                    || profile.getOfficerType() == BankOfficerType.SUPER_OFFICER) {
                throw new BusinessRuleException("Bank Super Officer cannot deactivate their own profile or another Super Officer; only Sub-Officers in your bank can be managed");
            }
        }

        if (isActive) {
            userRepository.findByIdForUpdate(profile.getUser().getId());
            branchRepository.findByIdForUpdate(profile.getBranch().getId());
            officerRepository.findByUserIdAndIsActiveTrue(profile.getUser().getId()).ifPresent(existing -> {
                if (!existing.getId().equals(profile.getId())) {
                    throw new ConflictException("User already has another active bank officer profile");
                }
            });
            if (profile.getOfficerType() == BankOfficerType.SUB_OFFICER) {
                boolean branchHasSubOfficer = officerRepository.findByBranchIdAndIsActiveTrue(profile.getBranch().getId()).stream()
                        .anyMatch(existing -> existing.getOfficerType() == BankOfficerType.SUB_OFFICER
                                && !existing.getId().equals(profile.getId()));
                if (branchHasSubOfficer) {
                    throw new ConflictException("Branch already has another active Bank Sub-Officer assigned");
                }
            }
        }

        boolean oldActive = Boolean.TRUE.equals(profile.getIsActive());
        profile.setIsActive(isActive);
        BankOfficerProfile saved = officerRepository.save(profile);
        auditService.log("UPDATE_STATUS", "bank_officer_profiles", saved.getId(),
                Map.of("isActive", oldActive), Map.of("isActive", isActive));
        return toOfficerResponse(saved);
    }

    private String normalizeBlank(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BankResponse toBankResponse(Bank bank) {
        return new BankResponse(
                bank.getId(),
                bank.getBankName(),
                bank.getBankCode(),
                bank.getAddress(),
                bank.getPhoneNumber(),
                bank.getIsActive()
        );
    }

    private BranchResponse toBranchResponse(BankBranch branch) {
        return new BranchResponse(
                branch.getId(),
                branch.getBank().getId(),
                branch.getBank().getBankName(),
                branch.getBranchName(),
                branch.getBranchCode(),
                branch.getAddress(),
                branch.getPhoneNumber(),
                branch.getIsActive()
        );
    }

    private BankOfficerResponse toOfficerResponse(BankOfficerProfile p) {
        return new BankOfficerResponse(
                p.getId(),
                p.getUser().getId(),
                p.getUser().getFullName(),
                p.getUser().getUsername(),
                p.getUser().getPhoneNumber(),
                p.getUser().getEmail(),
                p.getUser().getProfilePhoto(),
                p.getBank().getId(),
                p.getBank().getBankName(),
                p.getBranch().getId(),
                p.getBranch().getBranchName(),
                p.getOfficerType(),
                p.getIsActive()
        );
    }
}
