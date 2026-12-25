package com.farmermanagement.loan.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.bank.service.BankScopeService;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.collateral.service.CollateralService;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.loan.dto.LoanDtos.*;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoanService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");

    private final LoanRepository loanRepository;
    private final LoanRepaymentScheduleRepository scheduleRepository;
    private final LoanCollateralRepository loanCollateralRepository;
    private final CollateralAssetRepository collateralAssetRepository;
    private final CollateralService collateralService;
    private final LoanApplicationService applicationService;
    private final FarmerRegistrationService farmerRegistrationService;
    private final BankScopeService bankScopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public LoanResponse createLoan(CreateLoanRequest req) {
        LoanApplication application = applicationService.requireApplication(req.applicationId());
        UUID bankId = application.getBank() != null ? application.getBank().getId() : null;
        UUID branchId = application.getBranch() != null ? application.getBranch().getId() : null;
        bankScopeService.assertCanOperateOnBranch(bankId, branchId);

        if (application.getStatus() != LoanApplicationStatus.APPROVED) {
            throw new BusinessRuleException("Loan can only be created from an APPROVED application");
        }
        if (Boolean.FALSE.equals(application.getBank().getIsActive())) {
            throw new BusinessRuleException("Cannot create loan for an inactive bank");
        }
        if (Boolean.FALSE.equals(application.getBranch().getIsActive())) {
            throw new BusinessRuleException("Cannot create loan for an inactive branch");
        }
        if (application.getFarmer().getStatus() != FarmerStatus.ACTIVE) {
            throw new BusinessRuleException("Cannot create loan for an inactive/deleted farmer");
        }
        if (loanRepository.existsByApplicationId(application.getId())) {
            throw new ConflictException("A loan already exists for application: " + application.getId());
        }

        BigDecimal approvedAmount = req.approvedAmount().setScale(2, RoundingMode.HALF_UP);
        if (application.getRequestedAmount() != null
                && approvedAmount.compareTo(application.getRequestedAmount()) > 0) {
            throw new BusinessRuleException("Approved amount cannot exceed requested amount ("
                    + application.getRequestedAmount() + ")");
        }
        BigDecimal interestRate = req.interestRate().setScale(4, RoundingMode.HALF_UP);
        int termMonths = req.loanTermMonths();
        LocalDate disbursementDate = req.disbursementDate() != null ? req.disbursementDate() : LocalDate.now();
        LocalDate dueDate = disbursementDate.plusMonths(termMonths);

        BigDecimal totalInterest = calculateTotalInterest(approvedAmount, interestRate, termMonths);
        BigDecimal totalPayable = approvedAmount.add(totalInterest).setScale(2, RoundingMode.HALF_UP);

        Loan loan = loanRepository.save(Loan.builder()
                .application(application)
                .farmer(application.getFarmer())
                .bank(application.getBank())
                .originatingBranch(application.getBranch())
                .approvedAmount(approvedAmount)
                .interestRate(interestRate)
                .loanTermMonths(termMonths)
                .disbursementDate(disbursementDate)
                .dueDate(dueDate)
                .totalPayable(totalPayable)
                .paidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .outstandingBalance(totalPayable)
                .status(LoanStatus.ACTIVE)
                .approvedBy(securityUtils.currentUser())
                .build());

        List<LoanRepaymentSchedule> schedules = generateSchedules(loan, approvedAmount, totalInterest, termMonths, disbursementDate);
        List<LoanCollateral> collaterals = lockCollaterals(loan, req.collaterals());

        auditService.log("CREATE", "loans", loan.getId(), null,
                Map.of("applicationId", application.getId().toString(),
                        "approvedAmount", approvedAmount.toPlainString(),
                        "totalPayable", totalPayable.toPlainString(),
                        "collateralCount", collaterals.size()));

        return toResponse(loan, schedules, collaterals);
    }

    @Transactional
    public int processOverdueAndDefaultedLoans() {
        LocalDate today = LocalDate.now();
        List<Loan> activeLoans = loanRepository.findByStatus(LoanStatus.ACTIVE);
        if (activeLoans == null || activeLoans.isEmpty()) {
            return 0;
        }
        int defaultedCount = 0;
        for (Loan candidate : activeLoans) {
            Loan loan = candidate.getId() != null
                    ? loanRepository.findByIdForUpdate(candidate.getId()).orElse(candidate)
                    : candidate;
            if (loan.getStatus() != LoanStatus.ACTIVE) {
                continue;
            }
            List<LoanRepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loan.getId());
            for (LoanRepaymentSchedule s : schedules) {
                if ((s.getStatus() == InstallmentStatus.PENDING || s.getStatus() == InstallmentStatus.PARTIAL)
                        && s.getDueDate() != null
                        && s.getDueDate().isBefore(today)) {
                    s.setStatus(InstallmentStatus.OVERDUE);
                    scheduleRepository.save(s);
                }
            }
            if (loan.getDueDate() != null
                    && loan.getDueDate().isBefore(today)
                    && loan.getOutstandingBalance() != null
                    && loan.getOutstandingBalance().compareTo(BigDecimal.ZERO) > 0) {
                loan.setStatus(LoanStatus.DEFAULTED);
                loanRepository.save(loan);
                defaultedCount += 1;
                auditService.log("AUTO_DEFAULT", "loans", loan.getId(),
                        Map.of("status", LoanStatus.ACTIVE.name()),
                        Map.of("status", LoanStatus.DEFAULTED.name()));
            }
        }
        return defaultedCount;
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> listLoans(LoanStatus status, UUID branchId, UUID farmerId) {
        List<Loan> loans;
        if (bankScopeService.isSuperAdmin()) {
            if (branchId != null) {
                loans = loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(branchId);
            } else if (farmerId != null) {
                loans = loanRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
            } else {
                loans = loanRepository.findAll();
            }
        } else {
            UUID bankId = bankScopeService.requireCurrentOfficer().getBank().getId();
            if (branchId != null) {
                var branch = bankScopeService.requireBranch(branchId);
                bankScopeService.assertCanOperateOnBranch(branch.getBank().getId(), branchId);
                loans = loanRepository.findByOriginatingBranchIdOrderByCreatedAtDesc(branchId);
            } else if (farmerId != null) {
                loans = loanRepository.findByFarmerIdAndBankIdOrderByCreatedAtDesc(farmerId, bankId);
            } else if (status != null) {
                loans = loanRepository.findByBankIdAndStatusOrderByCreatedAtDesc(bankId, status);
            } else {
                loans = loanRepository.findByBankIdOrderByCreatedAtDesc(bankId);
            }
        }

        if (branchId != null && farmerId != null) {
            loans = loans.stream()
                    .filter(l -> l.getFarmer() != null && farmerId.equals(l.getFarmer().getId()))
                    .toList();
        }
        if (status != null) {
            loans = loans.stream().filter(l -> l.getStatus() == status).toList();
        }
        return loans.stream().map(l -> toResponse(l, null, null)).toList();
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoan(UUID loanId) {
        Loan loan = requireLoan(loanId);
        bankScopeService.assertCanAccessBank(loan.getBank().getId());
        List<LoanRepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId);
        List<LoanCollateral> collaterals = loanCollateralRepository.findByLoanId(loanId);
        return toResponse(loan, schedules, collaterals);
    }

    @Transactional(readOnly = true)
    public List<LoanScheduleResponse> getSchedule(UUID loanId) {
        Loan loan = requireLoan(loanId);
        bankScopeService.assertCanAccessBank(loan.getBank().getId());
        return scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId).stream()
                .map(this::toScheduleResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LoanCollateralResponse> getCollaterals(UUID loanId) {
        Loan loan = requireLoan(loanId);
        bankScopeService.assertCanAccessBank(loan.getBank().getId());
        return loanCollateralRepository.findByLoanId(loanId).stream()
                .map(this::toCollateralResponse)
                .toList();
    }

    @Transactional
    public LoanResponse markDefaulted(UUID loanId) {
        Loan loan = loanRepository.findByIdForUpdate(loanId)
                .or(() -> loanRepository.findById(loanId))
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + loanId));
        bankScopeService.assertCanManageBank(loan.getBank().getId());
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new BusinessRuleException("Only ACTIVE loans can be marked as DEFAULTED");
        }

        loan.setStatus(LoanStatus.DEFAULTED);
        Loan saved = loanRepository.save(loan);

        LocalDate today = LocalDate.now();
        List<LoanRepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId);
        for (LoanRepaymentSchedule s : schedules) {
            if ((s.getStatus() == InstallmentStatus.PENDING || s.getStatus() == InstallmentStatus.PARTIAL)
                    && s.getDueDate().isBefore(today)) {
                s.setStatus(InstallmentStatus.OVERDUE);
                scheduleRepository.save(s);
            }
        }

        auditService.log("MARK_DEFAULTED", "loans", loanId,
                Map.of("status", LoanStatus.ACTIVE.name()),
                Map.of("status", LoanStatus.DEFAULTED.name()));
        return toResponse(saved, schedules, loanCollateralRepository.findByLoanId(loanId));
    }

    public Loan requireLoan(UUID loanId) {
        return loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + loanId));
    }

    public BigDecimal calculateTotalInterest(BigDecimal principal, BigDecimal annualRatePercent, int termMonths) {
        if (annualRatePercent.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return principal
                .multiply(annualRatePercent)
                .divide(HUNDRED, 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(termMonths))
                .divide(TWELVE, 2, RoundingMode.HALF_UP);
    }

    private List<LoanRepaymentSchedule> generateSchedules(Loan loan,
                                                          BigDecimal principal,
                                                          BigDecimal totalInterest,
                                                          int termMonths,
                                                          LocalDate disbursementDate) {
        BigDecimal count = BigDecimal.valueOf(termMonths);
        BigDecimal basePrincipal = principal.divide(count, 2, RoundingMode.DOWN);
        BigDecimal baseInterest = totalInterest.divide(count, 2, RoundingMode.DOWN);

        BigDecimal principalRemainder = principal.subtract(basePrincipal.multiply(count));
        BigDecimal interestRemainder = totalInterest.subtract(baseInterest.multiply(count));

        List<LoanRepaymentSchedule> created = new ArrayList<>(termMonths);
        for (int i = 1; i <= termMonths; i++) {
            BigDecimal instPrincipal = i == termMonths ? basePrincipal.add(principalRemainder) : basePrincipal;
            BigDecimal instInterest = i == termMonths ? baseInterest.add(interestRemainder) : baseInterest;
            BigDecimal instTotal = instPrincipal.add(instInterest);

            created.add(scheduleRepository.save(LoanRepaymentSchedule.builder()
                    .loan(loan)
                    .installmentNumber(i)
                    .dueDate(disbursementDate.plusMonths(i))
                    .principalAmount(instPrincipal)
                    .interestAmount(instInterest)
                    .totalAmount(instTotal)
                    .paidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .status(InstallmentStatus.PENDING)
                    .build()));
        }
        return created;
    }

    private List<LoanCollateral> lockCollaterals(Loan loan, List<LoanCollateralLockRequest> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        Set<UUID> seenIds = new HashSet<>();
        List<LoanCollateral> savedCollaterals = new ArrayList<>(items.size());
        LocalDateTime now = LocalDateTime.now();

        for (LoanCollateralLockRequest item : items) {
            CollateralAsset asset;
            if (item.collateralAssetId() != null) {
                asset = collateralAssetRepository.findByIdForUpdate(item.collateralAssetId())
                        .or(() -> collateralAssetRepository.findById(item.collateralAssetId()))
                        .orElseThrow(() -> new ResourceNotFoundException("Collateral asset not found: " + item.collateralAssetId()));
            } else if (item.assetType() != null && item.sourceAssetId() != null) {
                CollateralAsset ensured = collateralService.ensureRegisteredForLoan(
                        loan.getFarmer().getId(), item.assetType(), item.sourceAssetId(), item.lockedValue());
                asset = collateralAssetRepository.findByIdForUpdate(ensured.getId()).orElse(ensured);
            } else {
                throw new BusinessRuleException("Each collateral entry must specify collateralAssetId or assetType and sourceAssetId");
            }
            if (!seenIds.add(asset.getId())) {
                throw new BusinessRuleException("Duplicate collateral asset in loan request: " + asset.getId());
            }

            if (!asset.getFarmer().getId().equals(loan.getFarmer().getId())) {
                throw new BusinessRuleException("Collateral asset does not belong to the loan's farmer: " + asset.getId());
            }
            if (Boolean.TRUE.equals(asset.getIsRemoved())) {
                throw new BusinessRuleException("Collateral asset has been removed and cannot secure a loan: " + asset.getId());
            }
            if (asset.getStatus() == CollateralStatus.LOCKED
                    || loanCollateralRepository.existsByCollateralAssetIdAndStatus(asset.getId(), LoanCollateralStatus.LOCKED)) {
                throw new ConflictException("Collateral asset is already locked by an active loan: " + asset.getId());
            }

            BigDecimal lockedValue = item.lockedValue();
            if (lockedValue == null) {
                lockedValue = asset.getCurrentValue() != null ? asset.getCurrentValue() : asset.getEstimatedValue();
            }
            if (lockedValue == null || lockedValue.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessRuleException("Locked collateral value must be positive for asset: " + asset.getId());
            }

            asset.setStatus(CollateralStatus.LOCKED);
            collateralAssetRepository.save(asset);

            savedCollaterals.add(loanCollateralRepository.save(LoanCollateral.builder()
                    .loan(loan)
                    .collateralAsset(asset)
                    .lockedValue(lockedValue.setScale(2, RoundingMode.HALF_UP))
                    .lockedQuantity(item.lockedQuantity())
                    .lockedAt(now)
                    .status(LoanCollateralStatus.LOCKED)
                    .build()));
        }
        return savedCollaterals;
    }

    public LoanScheduleResponse toScheduleResponse(LoanRepaymentSchedule s) {
        return new LoanScheduleResponse(
                s.getId(),
                s.getLoan().getId(),
                s.getInstallmentNumber(),
                s.getDueDate(),
                s.getPrincipalAmount(),
                s.getInterestAmount(),
                s.getTotalAmount(),
                s.getPaidAmount(),
                s.getStatus()
        );
    }

    public LoanCollateralResponse toCollateralResponse(LoanCollateral lc) {
        return new LoanCollateralResponse(
                lc.getId(),
                lc.getLoan().getId(),
                lc.getCollateralAsset().getId(),
                lc.getCollateralAsset().getAssetType(),
                lc.getLockedValue(),
                lc.getLockedQuantity(),
                lc.getLockedAt(),
                lc.getReleasedAt(),
                lc.getStatus()
        );
    }

    public LoanResponse toResponse(Loan l,
                                   List<LoanRepaymentSchedule> schedules,
                                   List<LoanCollateral> collaterals) {
        return new LoanResponse(
                l.getId(),
                l.getApplication().getId(),
                l.getFarmer().getId(),
                farmerRegistrationService.formatFullName(l.getFarmer()),
                l.getBank().getId(),
                l.getBank().getBankName(),
                l.getOriginatingBranch().getId(),
                l.getOriginatingBranch().getBranchName(),
                l.getApprovedAmount(),
                l.getInterestRate(),
                l.getLoanTermMonths(),
                l.getDisbursementDate(),
                l.getDueDate(),
                l.getTotalPayable(),
                l.getPaidAmount(),
                l.getOutstandingBalance(),
                l.getStatus(),
                l.getApprovedBy() != null ? l.getApprovedBy().getId() : null,
                l.getCreatedAt(),
                schedules != null ? schedules.stream().map(this::toScheduleResponse).toList() : null,
                collaterals != null ? collaterals.stream().map(this::toCollateralResponse).toList() : null
        );
    }
}
