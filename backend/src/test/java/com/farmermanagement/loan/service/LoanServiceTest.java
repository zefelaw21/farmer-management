package com.farmermanagement.loan.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.service.BankScopeService;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralAssetType;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.collateral.service.CollateralService;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.loan.dto.LoanDtos.CreateLoanRequest;
import com.farmermanagement.loan.dto.LoanDtos.LoanCollateralLockRequest;
import com.farmermanagement.loan.entity.InstallmentStatus;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.entity.LoanCollateral;
import com.farmermanagement.loan.entity.LoanCollateralStatus;
import com.farmermanagement.loan.entity.LoanRepaymentSchedule;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanCollateralRepository;
import com.farmermanagement.loan.repository.LoanRepaymentScheduleRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;
    @Mock
    private LoanRepaymentScheduleRepository scheduleRepository;
    @Mock
    private LoanCollateralRepository loanCollateralRepository;
    @Mock
    private CollateralAssetRepository collateralAssetRepository;
    @Mock
    private CollateralService collateralService;
    @Mock
    private LoanApplicationService applicationService;
    @Mock
    private FarmerRegistrationService farmerRegistrationService;
    @Mock
    private BankScopeService bankScopeService;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private LoanService loanService;

    @Test
    void createLoanCalculatesTotalPayableGeneratesSchedulesAndLocksCollateral() {
        UUID appId = UUID.randomUUID();
        UUID farmerId = UUID.randomUUID();
        UUID bankId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID collateralId = UUID.randomUUID();

        Farmer farmer = Farmer.builder().id(farmerId).firstName("Abebe").lastName("Kebede").status(FarmerStatus.ACTIVE).build();
        Bank bank = Bank.builder().id(bankId).bankName("CBE").isActive(true).build();
        BankBranch branch = BankBranch.builder().id(branchId).bank(bank).branchName("Jimma").isActive(true).build();
        LoanApplication app = LoanApplication.builder()
                .id(appId)
                .farmer(farmer)
                .bank(bank)
                .branch(branch)
                .status(LoanApplicationStatus.APPROVED)
                .build();

        CollateralAsset asset = CollateralAsset.builder()
                .id(collateralId)
                .farmer(farmer)
                .assetType(CollateralAssetType.LAND)
                .currentValue(new BigDecimal("50000.00"))
                .status(CollateralStatus.FREE)
                .build();

        when(applicationService.requireApplication(appId)).thenReturn(app);
        when(loanRepository.existsByApplicationId(appId)).thenReturn(false);
        when(securityUtils.currentUser()).thenReturn(User.builder().id(UUID.randomUUID()).build());
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> {
            Loan l = inv.getArgument(0);
            l.setId(UUID.randomUUID());
            return l;
        });
        when(scheduleRepository.save(any(LoanRepaymentSchedule.class))).thenAnswer(inv -> {
            LoanRepaymentSchedule s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });
        when(collateralAssetRepository.findById(collateralId)).thenReturn(Optional.of(asset));
        when(loanCollateralRepository.existsByCollateralAssetIdAndStatus(collateralId, LoanCollateralStatus.LOCKED))
                .thenReturn(false);
        when(collateralAssetRepository.save(any(CollateralAsset.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanCollateralRepository.save(any(LoanCollateral.class))).thenAnswer(inv -> {
            LoanCollateral lc = inv.getArgument(0);
            lc.setId(UUID.randomUUID());
            return lc;
        });
        when(farmerRegistrationService.formatFullName(farmer)).thenReturn("Abebe Kebede");

        var response = loanService.createLoan(new CreateLoanRequest(
                appId,
                new BigDecimal("10000.00"),
                new BigDecimal("12.0000"),
                6,
                LocalDate.of(2026, 1, 1),
                List.of(new LoanCollateralLockRequest(collateralId, null, null))
        ));

        // 10000 * 12% * (6/12) = 600.00 interest -> 10600.00 total payable
        assertEquals(new BigDecimal("10600.00"), response.totalPayable());
        assertEquals(new BigDecimal("10600.00"), response.outstandingBalance());
        assertEquals(LoanStatus.ACTIVE, response.status());
        assertEquals(6, response.schedules().size());

        BigDecimal scheduleSum = response.schedules().stream()
                .map(s -> s.totalAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("10600.00"), scheduleSum);
        assertEquals(CollateralStatus.LOCKED, asset.getStatus());
        assertEquals(1, response.collaterals().size());
        assertEquals(LoanCollateralStatus.LOCKED, response.collaterals().getFirst().status());
    }

    @Test
    void createLoanRejectsAlreadyLockedCollateral() {
        UUID appId = UUID.randomUUID();
        UUID farmerId = UUID.randomUUID();
        UUID collateralId = UUID.randomUUID();

        Farmer farmer = Farmer.builder().id(farmerId).status(FarmerStatus.ACTIVE).build();
        Bank bank = Bank.builder().id(UUID.randomUUID()).build();
        BankBranch branch = BankBranch.builder().id(UUID.randomUUID()).bank(bank).build();
        LoanApplication app = LoanApplication.builder()
                .id(appId).farmer(farmer).bank(bank).branch(branch).status(LoanApplicationStatus.APPROVED).build();
        CollateralAsset lockedAsset = CollateralAsset.builder()
                .id(collateralId).farmer(farmer).status(CollateralStatus.LOCKED).build();

        when(applicationService.requireApplication(appId)).thenReturn(app);
        when(loanRepository.existsByApplicationId(appId)).thenReturn(false);
        when(securityUtils.currentUser()).thenReturn(User.builder().id(UUID.randomUUID()).build());
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> {
            Loan l = inv.getArgument(0);
            l.setId(UUID.randomUUID());
            return l;
        });
        when(scheduleRepository.save(any(LoanRepaymentSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(collateralAssetRepository.findById(collateralId)).thenReturn(Optional.of(lockedAsset));

        assertThrows(ConflictException.class, () -> loanService.createLoan(new CreateLoanRequest(
                appId,
                new BigDecimal("5000.00"),
                new BigDecimal("10.0000"),
                3,
                LocalDate.of(2026, 1, 1),
                List.of(new LoanCollateralLockRequest(collateralId, new BigDecimal("5000.00"), null))
        )));
    }

    @Test
    void createLoanRejectsUnapprovedApplication() {
        UUID appId = UUID.randomUUID();
        Bank bank = Bank.builder().id(UUID.randomUUID()).build();
        LoanApplication pendingApp = LoanApplication.builder()
                .id(appId).bank(bank).status(LoanApplicationStatus.PENDING).build();

        when(applicationService.requireApplication(appId)).thenReturn(pendingApp);

        assertThrows(BusinessRuleException.class, () -> loanService.createLoan(new CreateLoanRequest(
                appId, new BigDecimal("5000.00"), new BigDecimal("10.0000"), 3, null, List.of())));
    }

    @Test
    void processOverdueAndDefaultedLoansMarksPastDueLoansDefaultedAndInstallmentsOverdue() {
        UUID pastDueLoanId = UUID.randomUUID();
        UUID currentLoanId = UUID.randomUUID();

        Loan pastDueLoan = Loan.builder()
                .id(pastDueLoanId)
                .status(LoanStatus.ACTIVE)
                .dueDate(LocalDate.now().minusDays(2))
                .outstandingBalance(new BigDecimal("500.00"))
                .build();

        Loan currentLoan = Loan.builder()
                .id(currentLoanId)
                .status(LoanStatus.ACTIVE)
                .dueDate(LocalDate.now().plusDays(10))
                .outstandingBalance(new BigDecimal("800.00"))
                .build();

        LoanRepaymentSchedule overdueInstallment = LoanRepaymentSchedule.builder()
                .id(UUID.randomUUID())
                .loan(pastDueLoan)
                .installmentNumber(1)
                .dueDate(LocalDate.now().minusDays(5))
                .status(InstallmentStatus.PENDING)
                .build();

        LoanRepaymentSchedule upcomingInstallment = LoanRepaymentSchedule.builder()
                .id(UUID.randomUUID())
                .loan(currentLoan)
                .installmentNumber(1)
                .dueDate(LocalDate.now().plusDays(10))
                .status(InstallmentStatus.PENDING)
                .build();

        when(loanRepository.findByStatus(LoanStatus.ACTIVE)).thenReturn(List.of(pastDueLoan, currentLoan));
        when(scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(pastDueLoanId))
                .thenReturn(List.of(overdueInstallment));
        when(scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(currentLoanId))
                .thenReturn(List.of(upcomingInstallment));
        when(scheduleRepository.save(any(LoanRepaymentSchedule.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        int defaultedCount = loanService.processOverdueAndDefaultedLoans();

        assertEquals(1, defaultedCount);
        assertEquals(LoanStatus.DEFAULTED, pastDueLoan.getStatus());
        assertEquals(InstallmentStatus.OVERDUE, overdueInstallment.getStatus());
        assertEquals(LoanStatus.ACTIVE, currentLoan.getStatus());
        assertEquals(InstallmentStatus.PENDING, upcomingInstallment.getStatus());
    }
}
