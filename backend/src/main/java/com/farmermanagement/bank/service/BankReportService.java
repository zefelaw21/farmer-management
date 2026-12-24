package com.farmermanagement.bank.service;

import com.farmermanagement.bank.dto.BankDtos.*;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.repayment.entity.Repayment;
import com.farmermanagement.repayment.repository.RepaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BankReportService {

    private final BankScopeService bankScopeService;
    private final BankRepository bankRepository;
    private final BankBranchRepository branchRepository;
    private final BankOfficerProfileRepository officerRepository;
    private final LoanApplicationRepository applicationRepository;
    private final LoanRepository loanRepository;
    private final RepaymentRepository repaymentRepository;

    @Transactional(readOnly = true)
    public BankPortfolioReportResponse getBankPortfolioReport(UUID requestedBankId) {
        if (!bankScopeService.isSuperAdmin()) {
            BankOfficerProfile officer = bankScopeService.requireCurrentOfficer();
            if (requestedBankId != null && !officer.getBank().getId().equals(requestedBankId)) {
                bankScopeService.assertCanAccessBank(requestedBankId);
            }
            if (officer.getOfficerType() == BankOfficerType.SUB_OFFICER) {
                return buildBranchPortfolioReport(officer.getBank(), officer.getBranch());
            }
            return buildBankPortfolioReport(officer.getBank());
        }
        Bank bank = resolveTargetBank(requestedBankId);
        return buildBankPortfolioReport(bank);
    }

    @Transactional(readOnly = true)
    public BankBranchesReportResponse getBranchesReport(UUID requestedBankId) {
        if (!bankScopeService.isSuperAdmin()) {
            BankOfficerProfile officer = bankScopeService.requireCurrentOfficer();
            if (requestedBankId != null && !officer.getBank().getId().equals(requestedBankId)) {
                bankScopeService.assertCanAccessBank(requestedBankId);
            }
            if (officer.getOfficerType() == BankOfficerType.SUB_OFFICER) {
                return new BankBranchesReportResponse(
                        officer.getBank().getId(),
                        officer.getBank().getBankName(),
                        List.of(buildBranchReport(officer.getBranch()))
                );
            }
        }
        Bank bank = resolveTargetBank(requestedBankId);
        List<BankBranch> branches = branchRepository.findByBankId(bank.getId());

        List<BranchLoanReportResponse> branchReports = branches.stream()
                .map(this::buildBranchReport)
                .toList();

        return new BankBranchesReportResponse(bank.getId(), bank.getBankName(), branchReports);
    }

    @Transactional(readOnly = true)
    public AllBanksOverviewResponse getAllBanksOverview() {
        List<Bank> allBanks = bankRepository.findAll();
        List<BankPortfolioReportResponse> bankSummaries = allBanks.stream()
                .map(this::buildBankPortfolioReport)
                .toList();

        List<BranchWithBankReportResponse> allBranchRows = allBanks.stream()
                .flatMap(bank -> branchRepository.findByBankId(bank.getId()).stream()
                        .map(branch -> {
                            BranchLoanReportResponse br = buildBranchReport(branch);
                            return new BranchWithBankReportResponse(
                                    bank.getId(),
                                    bank.getBankName(),
                                    bank.getBankCode(),
                                    br.branchId(),
                                    br.branchName(),
                                    br.branchCode(),
                                    br.totalApplications(),
                                    br.originatingLoansCount(),
                                    br.activeLoansCount(),
                                    br.totalDisbursedAmount(),
                                    br.totalOutstandingBalance(),
                                    br.repaymentsReceivedCount(),
                                    br.totalRepaymentsReceivedAmount()
                            );
                        }))
                .toList();

        BankPortfolioReportResponse totals = new BankPortfolioReportResponse(
                null,
                "All Registered Banks",
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::totalBranches).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::totalActiveOfficers).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::pendingApplications).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::approvedApplications).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::rejectedApplications).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::activeLoans).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::paidLoans).sum(),
                bankSummaries.stream().mapToLong(BankPortfolioReportResponse::defaultedLoans).sum(),
                bankSummaries.stream().map(BankPortfolioReportResponse::totalDisbursedAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                bankSummaries.stream().map(BankPortfolioReportResponse::totalPayableAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                bankSummaries.stream().map(BankPortfolioReportResponse::totalPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                bankSummaries.stream().map(BankPortfolioReportResponse::totalOutstandingBalance).reduce(BigDecimal.ZERO, BigDecimal::add)
        );

        return new AllBanksOverviewResponse(totals, bankSummaries, allBranchRows);
    }

    private BankPortfolioReportResponse buildBankPortfolioReport(Bank bank) {
        UUID bankId = bank.getId();

        long branches = branchRepository.findByBankId(bankId).size();
        long activeOfficers = officerRepository.findByBankId(bankId).stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsActive()))
                .count();

        long pendingApps = applicationRepository.countByBankIdAndStatus(bankId, LoanApplicationStatus.PENDING);
        long approvedApps = applicationRepository.countByBankIdAndStatus(bankId, LoanApplicationStatus.APPROVED);
        long rejectedApps = applicationRepository.countByBankIdAndStatus(bankId, LoanApplicationStatus.REJECTED);

        List<Loan> loans = loanRepository.findByBankIdOrderByCreatedAtDesc(bankId);
        return summarizeLoans(bankId, bank.getBankName(), branches, activeOfficers,
                pendingApps, approvedApps, rejectedApps, loans);
    }

    private BankPortfolioReportResponse buildBranchPortfolioReport(Bank bank, BankBranch branch) {
        UUID branchId = branch.getId();
        long activeOfficers = officerRepository.findByBranchIdAndIsActiveTrue(branchId).size();

        List<LoanApplication> branchApps = applicationRepository.findByBranchIdOrderByApplicationDateDesc(branchId);
        long pendingApps = branchApps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.PENDING).count();
        long approvedApps = branchApps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.APPROVED).count();
        long rejectedApps = branchApps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.REJECTED).count();

        List<Loan> loans = loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(branchId);
        return summarizeLoans(bank.getId(), bank.getBankName() + " — " + branch.getBranchName(),
                1L, activeOfficers, pendingApps, approvedApps, rejectedApps, loans);
    }

    private BankPortfolioReportResponse summarizeLoans(UUID bankId,
                                                       String displayName,
                                                       long branches,
                                                       long activeOfficers,
                                                       long pendingApps,
                                                       long approvedApps,
                                                       long rejectedApps,
                                                       List<Loan> loans) {
        long activeLoans = loans.stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count();
        long paidLoans = loans.stream().filter(l -> l.getStatus() == LoanStatus.PAID).count();
        long defaultedLoans = loans.stream().filter(l -> l.getStatus() == LoanStatus.DEFAULTED).count();

        BigDecimal totalDisbursed = loans.stream()
                .map(Loan::getApprovedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPayable = loans.stream()
                .map(l -> l.getTotalPayable() != null ? l.getTotalPayable() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = loans.stream()
                .map(Loan::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = loans.stream()
                .map(Loan::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new BankPortfolioReportResponse(
                bankId,
                displayName,
                branches,
                activeOfficers,
                pendingApps,
                approvedApps,
                rejectedApps,
                activeLoans,
                paidLoans,
                defaultedLoans,
                totalDisbursed,
                totalPayable,
                totalPaid,
                totalOutstanding
        );
    }

    private BranchLoanReportResponse buildBranchReport(BankBranch branch) {
        UUID branchId = branch.getId();
        long applications = applicationRepository.countByBranchId(branchId);
        List<Loan> originatingLoans = loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(branchId);
        long activeLoans = originatingLoans.stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count();

        BigDecimal totalDisbursed = originatingLoans.stream()
                .map(Loan::getApprovedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = originatingLoans.stream()
                .map(Loan::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Repayment> branchRepayments = repaymentRepository.findByReceivedAtBranchIdOrderByPaymentDateDesc(branchId);
        BigDecimal totalRepaymentsReceived = branchRepayments.stream()
                .map(Repayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new BranchLoanReportResponse(
                branchId,
                branch.getBranchName(),
                branch.getBranchCode(),
                applications,
                originatingLoans.size(),
                activeLoans,
                totalDisbursed,
                totalOutstanding,
                branchRepayments.size(),
                totalRepaymentsReceived
        );
    }

    private Bank resolveTargetBank(UUID requestedBankId) {
        if (bankScopeService.isSuperAdmin()) {
            if (requestedBankId == null) {
                throw new BusinessRuleException("bankId query parameter is required for Super Admin bank reports");
            }
            return bankScopeService.requireBank(requestedBankId);
        }
        Bank officerBank = bankScopeService.requireCurrentOfficer().getBank();
        if (requestedBankId != null && !officerBank.getId().equals(requestedBankId)) {
            bankScopeService.assertCanAccessBank(requestedBankId);
        }
        return officerBank;
    }
}
