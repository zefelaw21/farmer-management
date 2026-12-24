package com.farmermanagement.bank.service;

import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.repayment.repository.RepaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankReportServiceTest {

    @Mock private BankScopeService bankScopeService;
    @Mock private BankRepository bankRepository;
    @Mock private BankBranchRepository branchRepository;
    @Mock private BankOfficerProfileRepository officerRepository;
    @Mock private LoanApplicationRepository applicationRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private RepaymentRepository repaymentRepository;

    @InjectMocks
    private BankReportService reportService;

    @Test
    void subOfficerReportScopesStrictlyToOwnBranch() {
        UUID bankId = UUID.randomUUID();
        UUID ownBranchId = UUID.randomUUID();
        Bank bank = Bank.builder().id(bankId).bankName("CBE").bankCode("CBE").build();
        BankBranch ownBranch = BankBranch.builder()
                .id(ownBranchId).bank(bank).branchName("Jimma Main").branchCode("CBE-002").build();
        BankOfficerProfile subOfficer = BankOfficerProfile.builder()
                .id(UUID.randomUUID()).bank(bank).branch(ownBranch).officerType(BankOfficerType.SUB_OFFICER).build();

        when(bankScopeService.isSuperAdmin()).thenReturn(false);
        when(bankScopeService.requireCurrentOfficer()).thenReturn(subOfficer);
        when(officerRepository.findByBranchIdAndIsActiveTrue(ownBranchId)).thenReturn(List.of(subOfficer));
        when(applicationRepository.findByBranchIdOrderByApplicationDateDesc(ownBranchId)).thenReturn(List.of(
                LoanApplication.builder().status(LoanApplicationStatus.APPROVED).build(),
                LoanApplication.builder().status(LoanApplicationStatus.PENDING).build()
        ));
        when(loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(ownBranchId)).thenReturn(List.of(
                Loan.builder()
                        .status(LoanStatus.ACTIVE)
                        .approvedAmount(new BigDecimal("10000"))
                        .totalPayable(new BigDecimal("11000"))
                        .paidAmount(new BigDecimal("4000"))
                        .outstandingBalance(new BigDecimal("7000"))
                        .build()
        ));
        when(applicationRepository.countByBranchId(ownBranchId)).thenReturn(2L);
        when(repaymentRepository.findByReceivedAtBranchIdOrderByPaymentDateDesc(ownBranchId)).thenReturn(List.of());

        var summary = reportService.getBankPortfolioReport(bankId);
        var branches = reportService.getBranchesReport(bankId);

        assertEquals(1L, summary.totalBranches());
        assertEquals(1L, summary.activeLoans());
        assertEquals(0, new BigDecimal("7000").compareTo(summary.totalOutstandingBalance()));
        assertEquals(1, branches.branches().size());
        assertEquals(ownBranchId, branches.branches().get(0).branchId());
    }

    @Test
    void superAdminAllBanksOverviewAggregatesBanksAndBranches() {
        UUID bankId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        Bank bank = Bank.builder().id(bankId).bankName("Awash").bankCode("AWASH").build();
        BankBranch branch = BankBranch.builder().id(branchId).bank(bank).branchName("Finfinne").branchCode("AWB-001").build();

        when(bankRepository.findAll()).thenReturn(List.of(bank));
        when(branchRepository.findByBankId(bankId)).thenReturn(List.of(branch));
        when(officerRepository.findByBankId(bankId)).thenReturn(List.of());
        when(applicationRepository.countByBankIdAndStatus(bankId, LoanApplicationStatus.PENDING)).thenReturn(1L);
        when(applicationRepository.countByBankIdAndStatus(bankId, LoanApplicationStatus.APPROVED)).thenReturn(2L);
        when(applicationRepository.countByBankIdAndStatus(bankId, LoanApplicationStatus.REJECTED)).thenReturn(0L);
        when(loanRepository.findByBankIdOrderByCreatedAtDesc(bankId)).thenReturn(List.of(
                Loan.builder()
                        .status(LoanStatus.PAID)
                        .approvedAmount(new BigDecimal("5000"))
                        .totalPayable(new BigDecimal("5500"))
                        .paidAmount(new BigDecimal("5500"))
                        .outstandingBalance(BigDecimal.ZERO)
                        .build()
        ));
        when(applicationRepository.countByBranchId(branchId)).thenReturn(3L);
        when(loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(branchId)).thenReturn(List.of());
        when(repaymentRepository.findByReceivedAtBranchIdOrderByPaymentDateDesc(branchId)).thenReturn(List.of());

        var overview = reportService.getAllBanksOverview();

        assertEquals(1, overview.banks().size());
        assertEquals(1, overview.branches().size());
        assertEquals(1L, overview.totals().paidLoans());
        assertEquals(0, new BigDecimal("5000").compareTo(overview.totals().totalDisbursedAmount()));
    }
}
