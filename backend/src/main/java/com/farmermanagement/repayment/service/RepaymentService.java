package com.farmermanagement.repayment.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.service.BankScopeService;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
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
import com.farmermanagement.repayment.dto.RepaymentDtos.*;
import com.farmermanagement.repayment.entity.Repayment;
import com.farmermanagement.repayment.entity.RepaymentAllocation;
import com.farmermanagement.repayment.repository.RepaymentAllocationRepository;
import com.farmermanagement.repayment.repository.RepaymentRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RepaymentService {

    private final RepaymentRepository repaymentRepository;
    private final RepaymentAllocationRepository allocationRepository;
    private final LoanRepository loanRepository;
    private final LoanRepaymentScheduleRepository scheduleRepository;
    private final LoanCollateralRepository loanCollateralRepository;
    private final CollateralAssetRepository collateralAssetRepository;
    private final BankOfficerProfileRepository officerRepository;
    private final NotificationRepository notificationRepository;
    private final LoanService loanService;
    private final BankScopeService bankScopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public RepaymentResponse recordRepayment(RecordRepaymentRequest req) {
        BankOfficerProfile officer = bankScopeService.requireCurrentOfficer();
        Loan loan = loanService.requireLoan(req.loanId());
        bankScopeService.assertCanAccessBank(loan.getBank().getId());

        if (loan.getStatus() == LoanStatus.PAID
                || loan.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Loan is already fully repaid");
        }

        BankBranch receivingBranch = resolveReceivingBranch(officer, loan, req.receivedAtBranchId());
        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(loan.getOutstandingBalance()) > 0) {
            throw new BusinessRuleException("Repayment amount (" + amount
                    + ") exceeds outstanding balance (" + loan.getOutstandingBalance() + ")");
        }

        LocalDateTime paymentDate = req.paymentDate() != null ? req.paymentDate() : LocalDateTime.now();
        User actor = securityUtils.currentUser();

        Repayment savedRepayment = repaymentRepository.save(Repayment.builder()
                .loan(loan)
                .receivedAtBranch(receivingBranch)
                .acceptedBy(actor)
                .amount(amount)
                .paymentDate(paymentDate)
                .paymentMethod(req.paymentMethod())
                .referenceNumber(req.referenceNumber())
                .notes(req.notes())
                .build());

        List<RepaymentAllocation> allocations = allocateToSchedules(savedRepayment, loan, amount);

        BigDecimal newPaidAmount = loan.getPaidAmount().add(amount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newOutstanding = loan.getTotalPayable().subtract(newPaidAmount).setScale(2, RoundingMode.HALF_UP);
        loan.setPaidAmount(newPaidAmount);
        loan.setOutstandingBalance(newOutstanding);

        boolean collateralReleased = false;
        if (newOutstanding.compareTo(BigDecimal.ZERO) == 0) {
            loan.setStatus(LoanStatus.PAID);
            collateralReleased = releaseLoanCollaterals(loan, paymentDate);
        } else if (loan.getStatus() == LoanStatus.DEFAULTED
                && (loan.getDueDate() == null || !loan.getDueDate().isBefore(LocalDate.now()))) {
            boolean anyOverdueLeft = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loan.getId()).stream()
                    .anyMatch(s -> s.getStatus() == InstallmentStatus.OVERDUE);
            if (!anyOverdueLeft) {
                loan.setStatus(LoanStatus.ACTIVE);
            }
        }
        Loan savedLoan = loanRepository.save(loan);

        boolean crossBranch = !receivingBranch.getId().equals(loan.getOriginatingBranch().getId());
        if (crossBranch) {
            notifyOriginatingBranch(savedLoan, savedRepayment, receivingBranch, collateralReleased);
        }

        auditService.log("RECORD_REPAYMENT", "repayments", savedRepayment.getId(), null,
                Map.of("loanId", savedLoan.getId().toString(),
                        "amount", amount.toPlainString(),
                        "receivedAtBranchId", receivingBranch.getId().toString(),
                        "crossBranch", crossBranch,
                        "outstandingBalance", newOutstanding.toPlainString()));

        return toResponse(savedRepayment, savedLoan, collateralReleased, allocations);
    }

    @Transactional(readOnly = true)
    public List<RepaymentResponse> listByLoan(UUID loanId) {
        Loan loan = loanService.requireLoan(loanId);
        bankScopeService.assertCanAccessBank(loan.getBank().getId());
        return repaymentRepository.findByLoanIdOrderByPaymentDateDesc(loanId).stream()
                .map(r -> toResponse(r, loan, false, allocationRepository.findByRepaymentId(r.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public RepaymentResponse getRepayment(UUID repaymentId) {
        Repayment repayment = repaymentRepository.findById(repaymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Repayment not found: " + repaymentId));
        Loan loan = repayment.getLoan();
        bankScopeService.assertCanAccessBank(loan.getBank().getId());
        return toResponse(repayment, loan, false, allocationRepository.findByRepaymentId(repaymentId));
    }

    private BankBranch resolveReceivingBranch(BankOfficerProfile officer, Loan loan, UUID requestedBranchId) {
        if (requestedBranchId == null) {
            return officer.getBranch();
        }
        BankBranch branch = bankScopeService.requireActiveBranch(requestedBranchId);
        if (!branch.getBank().getId().equals(loan.getBank().getId())) {
            throw new ForbiddenOperationException("Repayment can only be recorded at a branch of the same bank");
        }
        if (officer.getOfficerType() == BankOfficerType.SUB_OFFICER
                && !branch.getId().equals(officer.getBranch().getId())) {
            throw new ForbiddenOperationException("Sub-officer can record repayments only at their assigned branch");
        }
        return branch;
    }

    private List<RepaymentAllocation> allocateToSchedules(Repayment repayment, Loan loan, BigDecimal totalAmount) {
        List<LoanRepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loan.getId());
        BigDecimal remaining = totalAmount;
        List<RepaymentAllocation> savedAllocations = new ArrayList<>();

        for (LoanRepaymentSchedule schedule : schedules) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal unpaid = schedule.getTotalAmount().subtract(schedule.getPaidAmount());
            if (unpaid.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal allocated = remaining.min(unpaid).setScale(2, RoundingMode.HALF_UP);
            savedAllocations.add(allocationRepository.save(RepaymentAllocation.builder()
                    .repayment(repayment)
                    .schedule(schedule)
                    .allocatedAmount(allocated)
                    .build()));

            BigDecimal updatedPaid = schedule.getPaidAmount().add(allocated).setScale(2, RoundingMode.HALF_UP);
            schedule.setPaidAmount(updatedPaid);
            schedule.setStatus(updatedPaid.compareTo(schedule.getTotalAmount()) >= 0
                    ? InstallmentStatus.PAID
                    : InstallmentStatus.PARTIAL);
            scheduleRepository.save(schedule);

            remaining = remaining.subtract(allocated);
        }

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessRuleException("Unable to allocate full repayment amount across repayment schedules");
        }
        return savedAllocations;
    }

    private boolean releaseLoanCollaterals(Loan loan, LocalDateTime releasedAt) {
        List<LoanCollateral> lockedLinks = loanCollateralRepository
                .findByLoanIdAndStatus(loan.getId(), LoanCollateralStatus.LOCKED);
        if (lockedLinks.isEmpty()) {
            return false;
        }
        for (LoanCollateral link : lockedLinks) {
            link.setStatus(LoanCollateralStatus.RELEASED);
            link.setReleasedAt(releasedAt);
            loanCollateralRepository.save(link);

            CollateralAsset asset = link.getCollateralAsset();
            if (!loanCollateralRepository.existsByCollateralAssetIdAndStatus(
                    asset.getId(), LoanCollateralStatus.LOCKED)) {
                asset.setStatus(CollateralStatus.FREE);
                collateralAssetRepository.save(asset);
            }
        }
        return true;
    }

    private void notifyOriginatingBranch(Loan loan,
                                         Repayment repayment,
                                         BankBranch receivingBranch,
                                         boolean collateralReleased) {
        Map<UUID, User> recipients = new LinkedHashMap<>();
        officerRepository.findByBranchIdAndIsActiveTrue(loan.getOriginatingBranch().getId())
                .forEach(p -> recipients.putIfAbsent(p.getUser().getId(), p.getUser()));
        if (loan.getApprovedBy() != null) {
            recipients.putIfAbsent(loan.getApprovedBy().getId(), loan.getApprovedBy());
        }

        String statusNote = collateralReleased
                ? " Loan is now fully PAID and linked collateral has been released."
                : " Remaining balance: " + loan.getOutstandingBalance() + ".";
        String message = "Repayment of " + repayment.getAmount() + " for loan " + loan.getId()
                + " was received at branch " + receivingBranch.getBranchName()
                + " (originating branch: " + loan.getOriginatingBranch().getBranchName() + ")."
                + statusNote;

        for (User recipient : recipients.values()) {
            notificationRepository.save(Notification.builder()
                    .user(recipient)
                    .title("Cross-Branch Loan Repayment Received")
                    .message(message)
                    .notificationType("CROSS_BRANCH_REPAYMENT")
                    .relatedEntityType("repayments")
                    .relatedEntityId(repayment.getId())
                    .isRead(false)
                    .build());
        }
    }

    private RepaymentResponse toResponse(Repayment r,
                                         Loan loan,
                                         boolean collateralReleased,
                                         List<RepaymentAllocation> allocations) {
        boolean crossBranch = !r.getReceivedAtBranch().getId().equals(loan.getOriginatingBranch().getId());
        List<RepaymentAllocationResponse> allocDtos = allocations.stream()
                .map(a -> new RepaymentAllocationResponse(
                        a.getId(),
                        r.getId(),
                        a.getSchedule().getId(),
                        a.getSchedule().getInstallmentNumber(),
                        a.getAllocatedAmount()
                ))
                .toList();

        return new RepaymentResponse(
                r.getId(),
                loan.getId(),
                loan.getBank().getId(),
                loan.getOriginatingBranch().getId(),
                r.getReceivedAtBranch().getId(),
                r.getReceivedAtBranch().getBranchName(),
                crossBranch,
                r.getAcceptedBy().getId(),
                r.getAmount(),
                r.getPaymentDate(),
                r.getPaymentMethod(),
                r.getReferenceNumber(),
                r.getNotes(),
                r.getCreatedAt(),
                loan.getPaidAmount(),
                loan.getOutstandingBalance(),
                loan.getStatus(),
                collateralReleased,
                allocDtos
        );
    }
}
