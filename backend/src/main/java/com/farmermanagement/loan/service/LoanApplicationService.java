package com.farmermanagement.loan.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.service.BankScopeService;
import com.farmermanagement.collateral.dto.CollateralDtos.CollateralAssetResponse;
import com.farmermanagement.collateral.service.CollateralService;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.BankFarmerLookupResponse;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.service.FarmerLookupService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.loan.dto.LoanDtos.*;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoanApplicationService {

    private final LoanApplicationRepository applicationRepository;
    private final FarmerRegistrationService farmerRegistrationService;
    private final FarmerLookupService farmerLookupService;
    private final CollateralService collateralService;
    private final BankScopeService bankScopeService;
    private final BankOfficerProfileRepository officerRepository;
    private final NotificationRepository notificationRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public BankFarmerSearchResponse searchFarmerByCode(String farmerCode) {
        if (!bankScopeService.isSuperAdmin()) {
            bankScopeService.requireCurrentOfficer();
        }
        BankFarmerLookupResponse lookup = farmerLookupService.lookupByCode(farmerCode);
        if (lookup.transferred() || lookup.farmerProfile() == null) {
            return new BankFarmerSearchResponse(lookup, List.of());
        }
        List<CollateralAssetResponse> collaterals = collateralService.listByFarmer(lookup.farmerProfile().id(), null);
        return new BankFarmerSearchResponse(lookup, collaterals);
    }

    @Transactional
    public LoanApplicationResponse submit(SubmitLoanApplicationRequest req) {
        BankOfficerProfile officer = bankScopeService.requireCurrentOfficer();
        BankBranch targetBranch = resolveTargetBranch(officer, req.branchId());
        Farmer farmer = farmerRegistrationService.requireActiveFarmer(req.farmerId());

        LoanApplication saved = applicationRepository.save(LoanApplication.builder()
                .farmer(farmer)
                .bank(officer.getBank())
                .branch(targetBranch)
                .requestedAmount(req.requestedAmount())
                .purpose(req.purpose())
                .applicationDate(LocalDate.now())
                .status(LoanApplicationStatus.PENDING)
                .build());

        auditService.log("CREATE", "loan_applications", saved.getId(), null,
                Map.of("farmerId", farmer.getId().toString(),
                        "bankId", officer.getBank().getId().toString(),
                        "branchId", targetBranch.getId().toString(),
                        "requestedAmount", req.requestedAmount().toPlainString()));

        notifySuperOfficersOfNewApplication(saved, farmer);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> list(LoanApplicationStatus status, UUID branchId, UUID farmerId) {
        List<LoanApplication> applications;
        if (bankScopeService.isSuperAdmin()) {
            if (branchId != null) {
                applications = applicationRepository.findByBranchIdOrderByApplicationDateDesc(branchId);
            } else if (farmerId != null) {
                applications = applicationRepository.findByFarmerIdOrderByApplicationDateDesc(farmerId);
            } else {
                applications = applicationRepository.findAll();
            }
            if (branchId != null && farmerId != null) {
                applications = applications.stream()
                        .filter(a -> a.getFarmer() != null && farmerId.equals(a.getFarmer().getId()))
                        .toList();
            }
            if (status != null) {
                applications = applications.stream().filter(a -> a.getStatus() == status).toList();
            }
            return applications.stream().map(this::toResponse).toList();
        }

        UUID bankId = bankScopeService.requireCurrentOfficer().getBank().getId();
        if (branchId != null) {
            BankBranch branch = bankScopeService.requireBranch(branchId);
            bankScopeService.assertCanOperateOnBranch(branch.getBank().getId(), branchId);
            applications = applicationRepository.findByBranchIdOrderByApplicationDateDesc(branchId);
        } else if (farmerId != null) {
            applications = applicationRepository.findByFarmerIdAndBankIdOrderByApplicationDateDesc(farmerId, bankId);
        } else if (status != null) {
            applications = applicationRepository.findByBankIdAndStatusOrderByApplicationDateDesc(bankId, status);
        } else {
            applications = applicationRepository.findByBankIdOrderByApplicationDateDesc(bankId);
        }

        if (branchId != null && farmerId != null) {
            applications = applications.stream()
                    .filter(a -> a.getFarmer() != null && farmerId.equals(a.getFarmer().getId()))
                    .toList();
        }
        if (status != null) {
            applications = applications.stream().filter(a -> a.getStatus() == status).toList();
        }
        return applications.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse get(UUID applicationId) {
        LoanApplication app = requireApplication(applicationId);
        bankScopeService.assertCanAccessBank(app.getBank().getId());
        return toResponse(app);
    }

    @Transactional
    public LoanApplicationResponse approve(UUID applicationId) {
        LoanApplication app = applicationRepository.findByIdForUpdate(applicationId)
                .or(() -> applicationRepository.findById(applicationId))
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found: " + applicationId));
        bankScopeService.assertCanOperateOnBranch(app.getBank().getId(), app.getBranch().getId());
        if (app.getStatus() != LoanApplicationStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING loan applications can be approved");
        }
        if (app.getFarmer().getStatus() != FarmerStatus.ACTIVE) {
            throw new BusinessRuleException("Cannot approve loan application for an inactive/deleted farmer");
        }
        if (Boolean.FALSE.equals(app.getBank().getIsActive())) {
            throw new BusinessRuleException("Cannot approve loan application for an inactive bank");
        }
        if (Boolean.FALSE.equals(app.getBranch().getIsActive())) {
            throw new BusinessRuleException("Cannot approve loan application for an inactive branch");
        }

        app.setStatus(LoanApplicationStatus.APPROVED);
        app.setReviewedBy(securityUtils.currentUser());
        app.setReviewedAt(LocalDateTime.now());
        app.setRejectionReason(null);
        LoanApplication saved = applicationRepository.save(app);

        auditService.log("APPROVE", "loan_applications", saved.getId(),
                Map.of("status", LoanApplicationStatus.PENDING.name()),
                Map.of("status", LoanApplicationStatus.APPROVED.name()));
        return toResponse(saved);
    }

    @Transactional
    public LoanApplicationResponse reject(UUID applicationId, RejectLoanApplicationRequest req) {
        LoanApplication app = applicationRepository.findByIdForUpdate(applicationId)
                .or(() -> applicationRepository.findById(applicationId))
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found: " + applicationId));
        bankScopeService.assertCanOperateOnBranch(app.getBank().getId(), app.getBranch().getId());
        if (app.getStatus() != LoanApplicationStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING loan applications can be rejected");
        }

        app.setStatus(LoanApplicationStatus.REJECTED);
        app.setReviewedBy(securityUtils.currentUser());
        app.setReviewedAt(LocalDateTime.now());
        app.setRejectionReason(req.rejectionReason().trim());
        LoanApplication saved = applicationRepository.save(app);

        auditService.log("REJECT", "loan_applications", saved.getId(),
                Map.of("status", LoanApplicationStatus.PENDING.name()),
                Map.of("status", LoanApplicationStatus.REJECTED.name(),
                        "rejectionReason", saved.getRejectionReason()));
        return toResponse(saved);
    }

    public LoanApplication requireApplication(UUID id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found: " + id));
    }

    private BankBranch resolveTargetBranch(BankOfficerProfile officer, UUID requestedBranchId) {
        if (requestedBranchId == null) {
            return officer.getBranch();
        }
        BankBranch branch = bankScopeService.requireActiveBranch(requestedBranchId);
        if (!branch.getBank().getId().equals(officer.getBank().getId())) {
            throw new ForbiddenOperationException("Cannot submit application for another bank's branch");
        }
        if (officer.getOfficerType() == BankOfficerType.SUB_OFFICER
                && !branch.getId().equals(officer.getBranch().getId())) {
            throw new ForbiddenOperationException("Sub-officer can submit applications only for their assigned branch");
        }
        return branch;
    }

    private void notifySuperOfficersOfNewApplication(LoanApplication application, Farmer farmer) {
        String farmerName = farmerRegistrationService.formatFullName(farmer);
        officerRepository.findByBankId(application.getBank().getId()).stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsActive())
                        && p.getOfficerType() == BankOfficerType.SUPER_OFFICER)
                .forEach(superOfficer -> notificationRepository.save(Notification.builder()
                        .user(superOfficer.getUser())
                        .title("New Loan Application Submitted")
                        .message("Loan application for " + farmerName + " ("
                                + application.getRequestedAmount() + ") submitted at branch "
                                + application.getBranch().getBranchName() + ".")
                        .notificationType("LOAN_APPLICATION_SUBMITTED")
                        .relatedEntityType("loan_applications")
                        .relatedEntityId(application.getId())
                        .isRead(false)
                        .build()));
    }

    public LoanApplicationResponse toResponse(LoanApplication a) {
        return new LoanApplicationResponse(
                a.getId(),
                a.getFarmer().getId(),
                farmerRegistrationService.formatFullName(a.getFarmer()),
                a.getBank().getId(),
                a.getBank().getBankName(),
                a.getBranch().getId(),
                a.getBranch().getBranchName(),
                a.getRequestedAmount(),
                a.getPurpose(),
                a.getApplicationDate(),
                a.getStatus(),
                a.getReviewedBy() != null ? a.getReviewedBy().getId() : null,
                a.getReviewedAt(),
                a.getRejectionReason()
        );
    }
}
