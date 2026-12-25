package com.farmermanagement.audit.service;

import com.farmermanagement.audit.dto.AuditDtos.DashboardSummaryResponse;
import com.farmermanagement.audit.repository.AuditLogRepository;
import com.farmermanagement.audit.repository.BackupRecordRepository;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import com.farmermanagement.marketprice.repository.PriceSuggestionRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.sync.entity.SyncStatus;
import com.farmermanagement.sync.repository.SyncRecordRepository;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BackupAndDashboardServiceTest {

    @Mock private BackupRecordRepository backupRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private FarmerRepository farmerRepository;
    @Mock private KebeleRepository kebeleRepository;
    @Mock private DaAssignmentRepository daAssignmentRepository;
    @Mock private CollateralAssetRepository collateralRepository;
    @Mock private FarmerTransferRepository transferRepository;
    @Mock private PriceSuggestionRepository priceSuggestionRepository;
    @Mock private SyncRecordRepository syncRecordRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private BankOfficerProfileRepository officerProfileRepository;
    @Mock private SecurityUtils securityUtils;

    @InjectMocks
    private BackupAndDashboardService service;

    @Test
    void superAdminSummaryIncludesActiveLoansOutstandingBalanceAndFiltersRemovedCollaterals() {
        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(true);
        when(farmerRepository.findByStatus(FarmerStatus.ACTIVE)).thenReturn(List.of(new Farmer(), new Farmer()));
        when(kebeleRepository.count()).thenReturn(6L);

        CollateralAsset free = CollateralAsset.builder().status(CollateralStatus.FREE).isRemoved(false).build();
        CollateralAsset locked = CollateralAsset.builder().status(CollateralStatus.LOCKED).isRemoved(false).build();
        CollateralAsset removed = CollateralAsset.builder().status(CollateralStatus.FREE).isRemoved(true).build();
        when(collateralRepository.findAll()).thenReturn(List.of(free, locked, removed));

        when(loanRepository.countByStatus(LoanStatus.ACTIVE)).thenReturn(2L);
        Loan activeLoan = Loan.builder().status(LoanStatus.ACTIVE).outstandingBalance(new BigDecimal("1500.50")).build();
        Loan defaultedLoan = Loan.builder().status(LoanStatus.DEFAULTED).outstandingBalance(new BigDecimal("499.50")).build();
        Loan paidLoan = Loan.builder().status(LoanStatus.PAID).outstandingBalance(BigDecimal.ZERO).build();
        when(loanRepository.findAll()).thenReturn(List.of(activeLoan, defaultedLoan, paidLoan));

        when(transferRepository.findAll()).thenReturn(List.of());
        when(priceSuggestionRepository.findByStatus(PriceSuggestionStatus.PENDING)).thenReturn(List.of());
        when(syncRecordRepository.findByStatus(SyncStatus.PENDING)).thenReturn(List.of());

        DashboardSummaryResponse res = service.getDashboardSummary();

        assertEquals(2L, res.totalActiveFarmers());
        assertEquals(6L, res.totalKebeles());
        assertEquals(2L, res.totalActiveLoans());
        assertEquals(1L, res.totalFreeCollaterals());
        assertEquals(1L, res.totalLockedCollaterals());
        assertEquals(0, new BigDecimal("2000.00").compareTo(res.totalOutstandingLoanBalance()));
    }

    @Test
    void daSummaryScopesMetricsToAssignedKebele() {
        UUID daId = UUID.randomUUID();
        UUID myKebeleId = UUID.randomUUID();
        UUID otherKebeleId = UUID.randomUUID();
        Kebele myKebele = Kebele.builder().id(myKebeleId).name("K1").build();
        Kebele otherKebele = Kebele.builder().id(otherKebeleId).name("K2").build();

        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(false);
        when(securityUtils.currentUserId()).thenReturn(daId);
        when(securityUtils.hasRole(RoleName.DA)).thenReturn(true);
        when(daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(daId)).thenReturn(Optional.empty());
        when(kebeleRepository.findByCurrentDaUserId(daId)).thenReturn(Optional.of(myKebele));

        when(farmerRepository.findByCurrentKebeleIdAndStatus(myKebeleId, FarmerStatus.ACTIVE))
                .thenReturn(List.of(Farmer.builder().id(UUID.randomUUID()).build()));

        Farmer myFarmer = Farmer.builder().currentKebele(myKebele).build();
        Farmer otherFarmer = Farmer.builder().currentKebele(otherKebele).build();
        when(collateralRepository.findAll()).thenReturn(List.of(
                CollateralAsset.builder().farmer(myFarmer).status(CollateralStatus.FREE).isRemoved(false).build(),
                CollateralAsset.builder().farmer(otherFarmer).status(CollateralStatus.FREE).isRemoved(false).build()
        ));
        when(transferRepository.findAll()).thenReturn(List.of());
        when(syncRecordRepository.findByUserIdAndStatus(daId, SyncStatus.PENDING)).thenReturn(List.of());

        DashboardSummaryResponse res = service.getDashboardSummary();

        assertEquals(1L, res.totalActiveFarmers());
        assertEquals(1L, res.totalKebeles());
        assertEquals(1L, res.totalFreeCollaterals());
        assertEquals(0L, res.totalActiveLoans());
    }

    @Test
    void bankOfficerSummaryScopesMetricsToBank() {
        UUID userId = UUID.randomUUID();
        UUID bankId = UUID.randomUUID();
        Bank bank = Bank.builder().id(bankId).bankName("CBE").build();
        BankOfficerProfile profile = BankOfficerProfile.builder().id(UUID.randomUUID()).bank(bank).build();

        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(false);
        when(securityUtils.currentUserId()).thenReturn(userId);
        when(securityUtils.hasRole(RoleName.DA)).thenReturn(false);
        when(officerProfileRepository.findByUserIdAndIsActiveTrue(userId)).thenReturn(Optional.of(profile));
        when(loanRepository.countByBankIdAndStatus(bankId, LoanStatus.ACTIVE)).thenReturn(3L);
        when(loanRepository.findByBankIdOrderByCreatedAtDesc(bankId)).thenReturn(List.of(
                Loan.builder().status(LoanStatus.ACTIVE).outstandingBalance(new BigDecimal("10000")).build(),
                Loan.builder().status(LoanStatus.PAID).outstandingBalance(new BigDecimal("500")).build()
        ));

        DashboardSummaryResponse res = service.getDashboardSummary();

        assertEquals(0L, res.totalActiveFarmers());
        assertEquals(3L, res.totalActiveLoans());
        assertEquals(0, new BigDecimal("10000").compareTo(res.totalOutstandingLoanBalance()));
    }

    @Test
    void bankSubOfficerSummaryScopesMetricsToAssignedBranch() {
        UUID userId = UUID.randomUUID();
        UUID bankId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        Bank bank = Bank.builder().id(bankId).bankName("CBE").isActive(true).build();
        com.farmermanagement.bank.entity.BankBranch branch = com.farmermanagement.bank.entity.BankBranch.builder()
                .id(branchId).bank(bank).branchName("Tana").isActive(true).build();
        BankOfficerProfile profile = BankOfficerProfile.builder()
                .id(UUID.randomUUID())
                .bank(bank)
                .branch(branch)
                .officerType(com.farmermanagement.bank.entity.BankOfficerType.SUB_OFFICER)
                .build();

        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(false);
        when(securityUtils.currentUserId()).thenReturn(userId);
        when(securityUtils.hasRole(RoleName.DA)).thenReturn(false);
        when(officerProfileRepository.findByUserIdAndIsActiveTrue(userId)).thenReturn(Optional.of(profile));
        when(loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(branchId)).thenReturn(List.of(
                Loan.builder().status(LoanStatus.ACTIVE).outstandingBalance(new BigDecimal("4500")).build(),
                Loan.builder().status(LoanStatus.DEFAULTED).outstandingBalance(new BigDecimal("1500")).build(),
                Loan.builder().status(LoanStatus.PAID).outstandingBalance(BigDecimal.ZERO).build()
        ));

        DashboardSummaryResponse res = service.getDashboardSummary();

        assertEquals(1L, res.totalActiveLoans());
        assertEquals(0, new BigDecimal("6000").compareTo(res.totalOutstandingLoanBalance()));
    }
}
