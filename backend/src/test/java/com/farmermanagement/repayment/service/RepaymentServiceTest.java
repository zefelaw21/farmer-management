package com.farmermanagement.repayment.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.service.BankScopeService;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.loan.entity.InstallmentStatus;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanCollateral;
import com.farmermanagement.loan.entity.LoanCollateralStatus;
import com.farmermanagement.loan.entity.LoanRepaymentSchedule;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanCollateralRepository;
import com.farmermanagement.loan.repository.LoanRepaymentScheduleRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.loan.service.LoanService;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.repayment.dto.RepaymentDtos.RecordRepaymentRequest;
import com.farmermanagement.repayment.entity.Repayment;
import com.farmermanagement.repayment.entity.RepaymentAllocation;
import com.farmermanagement.repayment.repository.RepaymentAllocationRepository;
import com.farmermanagement.repayment.repository.RepaymentRepository;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepaymentServiceTest {

    @Mock
    private RepaymentRepository repaymentRepository;
    @Mock
    private RepaymentAllocationRepository allocationRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private LoanRepaymentScheduleRepository scheduleRepository;
    @Mock
    private LoanCollateralRepository loanCollateralRepository;
    @Mock
    private CollateralAssetRepository collateralAssetRepository;
    @Mock
    private BankOfficerProfileRepository officerRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private LoanService loanService;
    @Mock
    private BankScopeService bankScopeService;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private RepaymentService repaymentService;

    @Test
    void crossBranchFullRepaymentAllocatesSchedulesNotifiesOriginatingBranchAndReleasesCollateral() {
        UUID bankId = UUID.randomUUID();
        UUID originatingBranchId = UUID.randomUUID();
        UUID receivingBranchId = UUID.randomUUID();
        UUID loanId = UUID.randomUUID();

        Bank bank = Bank.builder().id(bankId).bankName("CBE").isActive(true).build();
        BankBranch origBranch = BankBranch.builder().id(originatingBranchId).bank(bank).branchName("Adama").isActive(true).build();
        BankBranch recvBranch = BankBranch.builder().id(receivingBranchId).bank(bank).branchName("Bishoftu").isActive(true).build();

        User origOfficerUser = User.builder().id(UUID.randomUUID()).username("orig_off").build();
        User recvOfficerUser = User.builder().id(UUID.randomUUID()).username("recv_off").build();
        BankOfficerProfile recvOfficerProfile = BankOfficerProfile.builder()
                .id(UUID.randomUUID()).user(recvOfficerUser).bank(bank).branch(recvBranch)
                .officerType(BankOfficerType.SUB_OFFICER).isActive(true).build();
        BankOfficerProfile origOfficerProfile = BankOfficerProfile.builder()
                .id(UUID.randomUUID()).user(origOfficerUser).bank(bank).branch(origBranch)
                .officerType(BankOfficerType.SUB_OFFICER).isActive(true).build();

        Loan loan = Loan.builder()
                .id(loanId)
                .bank(bank)
                .originatingBranch(origBranch)
                .totalPayable(new BigDecimal("1000.00"))
                .paidAmount(BigDecimal.ZERO.setScale(2))
                .outstandingBalance(new BigDecimal("1000.00"))
                .status(LoanStatus.ACTIVE)
                .build();

        LoanRepaymentSchedule s1 = LoanRepaymentSchedule.builder()
                .id(UUID.randomUUID()).loan(loan).installmentNumber(1).dueDate(LocalDate.now())
                .totalAmount(new BigDecimal("500.00")).paidAmount(BigDecimal.ZERO.setScale(2))
                .status(InstallmentStatus.PENDING).build();
        LoanRepaymentSchedule s2 = LoanRepaymentSchedule.builder()
                .id(UUID.randomUUID()).loan(loan).installmentNumber(2).dueDate(LocalDate.now().plusMonths(1))
                .totalAmount(new BigDecimal("500.00")).paidAmount(BigDecimal.ZERO.setScale(2))
                .status(InstallmentStatus.PENDING).build();

        CollateralAsset asset = CollateralAsset.builder()
                .id(UUID.randomUUID()).status(CollateralStatus.LOCKED).build();
        LoanCollateral loanCollateral = LoanCollateral.builder()
                .id(UUID.randomUUID()).loan(loan).collateralAsset(asset).status(LoanCollateralStatus.LOCKED).build();

        when(bankScopeService.requireCurrentOfficer()).thenReturn(recvOfficerProfile);
        when(loanService.requireLoan(loanId)).thenReturn(loan);
        when(securityUtils.currentUser()).thenReturn(recvOfficerUser);
        when(repaymentRepository.save(any(Repayment.class))).thenAnswer(inv -> {
            Repayment r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });
        when(scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId)).thenReturn(List.of(s1, s2));
        when(allocationRepository.save(any(RepaymentAllocation.class))).thenAnswer(inv -> {
            RepaymentAllocation a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });
        when(scheduleRepository.save(any(LoanRepaymentSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanCollateralRepository.findByLoanIdAndStatus(loanId, LoanCollateralStatus.LOCKED))
                .thenReturn(List.of(loanCollateral));
        when(loanCollateralRepository.existsByCollateralAssetIdAndStatus(asset.getId(), LoanCollateralStatus.LOCKED))
                .thenReturn(false);
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(officerRepository.findByBranchIdAndIsActiveTrue(originatingBranchId))
                .thenReturn(List.of(origOfficerProfile));

        var res = repaymentService.recordRepayment(new RecordRepaymentRequest(
                loanId, null, new BigDecimal("1000.00"), null, "CASH", "REF-1", "Full payoff"));

        assertTrue(res.crossBranchRepayment());
        assertTrue(res.collateralReleased());
        assertEquals(LoanStatus.PAID, res.updatedLoanStatus());
        assertEquals(new BigDecimal("0.00"), res.updatedLoanOutstandingBalance());
        assertEquals(2, res.allocations().size());
        assertEquals(InstallmentStatus.PAID, s1.getStatus());
        assertEquals(InstallmentStatus.PAID, s2.getStatus());
        assertEquals(LoanCollateralStatus.RELEASED, loanCollateral.getStatus());
        assertEquals(CollateralStatus.FREE, asset.getStatus());
        verify(notificationRepository, atLeastOnce()).save(any(Notification.class));
    }

    @Test
    void recordRepaymentRejectsOverpayment() {
        UUID bankId = UUID.randomUUID();
        UUID loanId = UUID.randomUUID();
        Bank bank = Bank.builder().id(bankId).isActive(true).build();
        BankBranch branch = BankBranch.builder().id(UUID.randomUUID()).bank(bank).isActive(true).build();
        BankOfficerProfile officer = BankOfficerProfile.builder()
                .bank(bank).branch(branch).officerType(BankOfficerType.SUB_OFFICER).isActive(true).build();
        Loan loan = Loan.builder()
                .id(loanId).bank(bank).originatingBranch(branch)
                .outstandingBalance(new BigDecimal("300.00")).status(LoanStatus.ACTIVE).build();

        when(bankScopeService.requireCurrentOfficer()).thenReturn(officer);
        when(loanService.requireLoan(loanId)).thenReturn(loan);

        assertThrows(BusinessRuleException.class, () -> repaymentService.recordRepayment(
                new RecordRepaymentRequest(loanId, null, new BigDecimal("350.00"), null, "CASH", null, null)));
    }
}
