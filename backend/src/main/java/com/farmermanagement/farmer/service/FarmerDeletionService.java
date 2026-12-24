package com.farmermanagement.farmer.service;

import com.farmermanagement.farmer.dto.FarmerDtos.FarmerResponse;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FarmerDeletionService {

    private final FarmerRepository farmerRepository;
    private final CollateralAssetRepository collateralRepository;
    private final LoanRepository loanRepository;
    private final LoanApplicationRepository loanApplicationRepository;
    private final FarmerTransferRepository farmerTransferRepository;
    private final FarmerRegistrationService registrationService;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public void softDelete(UUID farmerId) {
        Farmer farmer = registrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        farmer.setStatus(FarmerStatus.DELETED);
        farmer.setDeletedAt(LocalDateTime.now());
        farmer.setDeletedBy(securityUtils.currentUser());
        farmerRepository.save(farmer);
        auditService.log("SOFT_DELETE", "farmers", farmerId,
                Map.of("status", "ACTIVE"), Map.of("status", "DELETED"));
    }

    @Transactional
    public FarmerResponse restore(UUID farmerId) {
        securityUtils.requireAnyRole(RoleName.SUPER_ADMIN);
        Farmer farmer = farmerRepository.findById(farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found: " + farmerId));
        farmer.setStatus(FarmerStatus.ACTIVE);
        farmer.setDeletedAt(null);
        farmer.setDeletedBy(null);
        Farmer saved = farmerRepository.save(farmer);
        auditService.log("RESTORE", "farmers", farmerId,
                Map.of("status", "DELETED"), Map.of("status", "ACTIVE"));
        return registrationService.toResponse(saved);
    }

    @Transactional
    public void permanentDelete(UUID farmerId, boolean confirmed) {
        securityUtils.requireAnyRole(RoleName.SUPER_ADMIN);
        if (!confirmed) {
            throw new BusinessRuleException("Permanent deletion requires Super Admin confirmation");
        }
        Farmer farmer = farmerRepository.findById(farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found: " + farmerId));
        if (loanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)) {
            throw new BusinessRuleException("Cannot permanently delete farmer while active loans exist");
        }
        if (!collateralRepository.findByFarmerIdAndStatus(farmerId, CollateralStatus.LOCKED).isEmpty()) {
            throw new BusinessRuleException("Cannot permanently delete farmer while locked collateral exists");
        }
        if (!loanRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId).isEmpty()
                || !loanApplicationRepository.findByFarmerIdOrderByApplicationDateDesc(farmerId).isEmpty()
                || !farmerTransferRepository.findByFarmerIdOrderByRequestDateDesc(farmerId).isEmpty()) {
            throw new ConflictException("Cannot permanently delete farmer because historical loan or transfer records reference them");
        }
        auditService.log("PERMANENT_DELETE", "farmers", farmerId,
                Map.of("status", farmer.getStatus().name()), null);
        farmerRepository.delete(farmer);
    }
}
