package com.farmermanagement.bank.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.entity.UserRole;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.bank.dto.BankDtos.AssignOfficerRequest;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankServiceTest {

    @Mock
    private BankRepository bankRepository;
    @Mock
    private BankBranchRepository branchRepository;
    @Mock
    private BankOfficerProfileRepository officerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private BankScopeService bankScopeService;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private BankService bankService;

    @Test
    void assignOfficerRequiresMatchingBankRole() {
        UUID bankId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Bank bank = Bank.builder().id(bankId).bankName("Abay Bank").isActive(true).build();
        BankBranch branch = BankBranch.builder().id(branchId).bank(bank).branchName("Main").isActive(true).build();
        User user = User.builder().id(userId).fullName("Officer One").username("off1").isActive(true).build();
        UserRole wrongRole = UserRole.builder()
                .user(user)
                .role(Role.builder().name(RoleName.DA).build())
                .build();

        when(bankScopeService.requireActiveBank(bankId)).thenReturn(bank);
        when(bankScopeService.requireActiveBranch(branchId)).thenReturn(branch);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRoleRepository.findByUserId(userId)).thenReturn(List.of(wrongRole));

        assertThrows(BusinessRuleException.class, () -> bankService.assignOfficer(
                new AssignOfficerRequest(userId, bankId, branchId, BankOfficerType.SUB_OFFICER)));
    }

    @Test
    void assignOfficerSucceedsWhenRoleAndBranchMatch() {
        UUID bankId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Bank bank = Bank.builder().id(bankId).bankName("Abay Bank").isActive(true).build();
        BankBranch branch = BankBranch.builder().id(branchId).bank(bank).branchName("Main").isActive(true).build();
        User user = User.builder().id(userId).fullName("Officer One").username("off1").isActive(true).build();
        UserRole bankRole = UserRole.builder()
                .user(user)
                .role(Role.builder().name(RoleName.BANK_SUB_OFFICER).build())
                .build();

        when(bankScopeService.requireActiveBank(bankId)).thenReturn(bank);
        when(bankScopeService.requireActiveBranch(branchId)).thenReturn(branch);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRoleRepository.findByUserId(userId)).thenReturn(List.of(bankRole));
        when(officerRepository.findByUserIdAndIsActiveTrue(userId)).thenReturn(Optional.empty());
        when(officerRepository.save(any(BankOfficerProfile.class))).thenAnswer(inv -> {
            BankOfficerProfile p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        var res = bankService.assignOfficer(
                new AssignOfficerRequest(userId, bankId, branchId, BankOfficerType.SUB_OFFICER));

        assertEquals(bankId, res.bankId());
        assertEquals(branchId, res.branchId());
        assertEquals(BankOfficerType.SUB_OFFICER, res.officerType());
    }

    @Test
    void superAdminCannotAssignSubOfficer() {
        when(bankScopeService.isSuperAdmin()).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> bankService.assignOfficer(
                new AssignOfficerRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), BankOfficerType.SUB_OFFICER)));
    }

    @Test
    void bankSuperOfficerCannotAssignSuperOfficer() {
        when(bankScopeService.isSuperAdmin()).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> bankService.assignOfficer(
                new AssignOfficerRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), BankOfficerType.SUPER_OFFICER)));
    }

    @Test
    void listAvailableOfficerCandidatesReturnsOnlyUnassignedSubOfficersForBankSuperOfficer() {
        UUID assignedId = UUID.randomUUID();
        UUID freeSubId = UUID.randomUUID();
        UUID superId = UUID.randomUUID();

        User assignedUser = User.builder().id(assignedId).fullName("Assigned").username("sub1").isActive(true).build();
        User freeSub = User.builder().id(freeSubId).fullName("Free Sub").username("sub2").isActive(true).build();
        User superUser = User.builder().id(superId).fullName("Super").username("sup1").isActive(true).build();

        when(bankScopeService.isSuperAdmin()).thenReturn(false);
        when(bankScopeService.requireCurrentOfficer()).thenReturn(
                BankOfficerProfile.builder().officerType(BankOfficerType.SUPER_OFFICER).build());
        when(officerRepository.findAll()).thenReturn(List.of(
                BankOfficerProfile.builder().user(assignedUser).isActive(true).build()));
        when(userRepository.findAll()).thenReturn(List.of(assignedUser, freeSub, superUser));
        when(userRoleRepository.findByUserId(freeSubId)).thenReturn(List.of(
                UserRole.builder().user(freeSub).role(Role.builder().name(RoleName.BANK_SUB_OFFICER).build()).build()));
        when(userRoleRepository.findByUserId(superId)).thenReturn(List.of(
                UserRole.builder().user(superUser).role(Role.builder().name(RoleName.BANK_SUPER_OFFICER).build()).build()));

        var candidates = bankService.listAvailableOfficerCandidates();

        assertEquals(1, candidates.size());
        assertEquals(freeSubId, candidates.get(0).id());
        assertEquals(RoleName.BANK_SUB_OFFICER, candidates.get(0).role());
    }

    @Test
    void bankSuperOfficerCannotDeactivateOwnBranchOrOwnProfile() {
        UUID bankId = UUID.randomUUID();
        UUID ownBranchId = UUID.randomUUID();
        UUID subBranchId = UUID.randomUUID();
        UUID ownProfileId = UUID.randomUUID();
        UUID subProfileId = UUID.randomUUID();

        Bank bank = Bank.builder().id(bankId).bankName("CBE").isActive(true).build();
        BankBranch ownBranch = BankBranch.builder().id(ownBranchId).bank(bank).branchName("Head Office").isActive(true).build();
        BankBranch subBranch = BankBranch.builder().id(subBranchId).bank(bank).branchName("Serbo").isActive(true).build();
        User supUser = User.builder().id(UUID.randomUUID()).fullName("Super").username("cbe_sup").build();
        User subUser = User.builder().id(UUID.randomUUID()).fullName("Sub").username("cbe_sub").build();

        BankOfficerProfile currentSuper = BankOfficerProfile.builder()
                .id(ownProfileId).user(supUser).bank(bank).branch(ownBranch)
                .officerType(BankOfficerType.SUPER_OFFICER).isActive(true).build();
        BankOfficerProfile subOfficer = BankOfficerProfile.builder()
                .id(subProfileId).user(subUser).bank(bank).branch(subBranch)
                .officerType(BankOfficerType.SUB_OFFICER).isActive(true).build();

        when(bankScopeService.isSuperAdmin()).thenReturn(false);
        when(bankScopeService.requireCurrentOfficer()).thenReturn(currentSuper);
        when(bankScopeService.requireBranch(ownBranchId)).thenReturn(ownBranch);
        when(bankScopeService.requireBranch(subBranchId)).thenReturn(subBranch);
        when(branchRepository.save(any(BankBranch.class))).thenAnswer(inv -> inv.getArgument(0));
        when(officerRepository.findById(ownProfileId)).thenReturn(Optional.of(currentSuper));
        when(officerRepository.findById(subProfileId)).thenReturn(Optional.of(subOfficer));
        when(officerRepository.save(any(BankOfficerProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(BusinessRuleException.class, () -> bankService.updateBranchStatus(ownBranchId, false));
        assertThrows(BusinessRuleException.class, () -> bankService.updateOfficerStatus(ownProfileId, false));

        var subBranchRes = bankService.updateBranchStatus(subBranchId, false);
        var subOfficerRes = bankService.updateOfficerStatus(subProfileId, false);
        assertEquals(false, subBranchRes.isActive());
        assertEquals(false, subOfficerRes.isActive());
    }
}
