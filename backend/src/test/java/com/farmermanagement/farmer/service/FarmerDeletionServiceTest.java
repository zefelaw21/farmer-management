package com.farmermanagement.farmer.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmerDeletionServiceTest {

    @Mock private FarmerRepository farmerRepository;
    @Mock private CollateralAssetRepository collateralRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private LoanApplicationRepository loanApplicationRepository;
    @Mock private FarmerTransferRepository farmerTransferRepository;
    @Mock private FarmerRegistrationService registrationService;
    @Mock private AccessScopeService scopeService;
    @Mock private SecurityUtils securityUtils;
    @Mock private AuditService auditService;

    @InjectMocks
    private FarmerDeletionService service;

    @Test
    void permanentDeleteRejectsFarmerWithActiveLoan() {
        UUID farmerId = UUID.randomUUID();
        Farmer farmer = Farmer.builder().id(farmerId).status(FarmerStatus.DELETED).build();
        when(farmerRepository.findById(farmerId)).thenReturn(Optional.of(farmer));
        when(loanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.permanentDelete(farmerId, true));
    }

    @Test
    void permanentDeleteRejectsFarmerWithLockedCollateral() {
        UUID farmerId = UUID.randomUUID();
        Farmer farmer = Farmer.builder().id(farmerId).status(FarmerStatus.DELETED).build();
        when(farmerRepository.findById(farmerId)).thenReturn(Optional.of(farmer));
        when(loanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)).thenReturn(false);
        when(collateralRepository.findByFarmerIdAndStatus(farmerId, CollateralStatus.LOCKED))
                .thenReturn(List.of(new CollateralAsset()));

        assertThrows(BusinessRuleException.class, () -> service.permanentDelete(farmerId, true));
    }

    @Test
    void permanentDeleteThrowsConflictWhenHistoricalLoansExist() {
        UUID farmerId = UUID.randomUUID();
        Farmer farmer = Farmer.builder().id(farmerId).status(FarmerStatus.DELETED).build();
        when(farmerRepository.findById(farmerId)).thenReturn(Optional.of(farmer));
        when(loanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)).thenReturn(false);
        when(collateralRepository.findByFarmerIdAndStatus(farmerId, CollateralStatus.LOCKED)).thenReturn(List.of());
        when(loanRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId)).thenReturn(List.of(new Loan()));

        assertThrows(ConflictException.class, () -> service.permanentDelete(farmerId, true));
    }

    @Test
    void permanentDeleteThrowsConflictWhenLoanApplicationsExist() {
        UUID farmerId = UUID.randomUUID();
        Farmer farmer = Farmer.builder().id(farmerId).status(FarmerStatus.DELETED).build();
        when(farmerRepository.findById(farmerId)).thenReturn(Optional.of(farmer));
        when(loanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)).thenReturn(false);
        when(collateralRepository.findByFarmerIdAndStatus(farmerId, CollateralStatus.LOCKED)).thenReturn(List.of());
        when(loanRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId)).thenReturn(List.of());
        when(loanApplicationRepository.findByFarmerIdOrderByApplicationDateDesc(farmerId))
                .thenReturn(List.of(new LoanApplication()));

        assertThrows(ConflictException.class, () -> service.permanentDelete(farmerId, true));
    }

    @Test
    void permanentDeleteSucceedsWhenNoDependenciesExist() {
        UUID farmerId = UUID.randomUUID();
        Farmer farmer = Farmer.builder().id(farmerId).status(FarmerStatus.DELETED).build();
        when(farmerRepository.findById(farmerId)).thenReturn(Optional.of(farmer));
        when(loanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)).thenReturn(false);
        when(collateralRepository.findByFarmerIdAndStatus(farmerId, CollateralStatus.LOCKED)).thenReturn(List.of());
        when(loanRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId)).thenReturn(List.of());
        when(loanApplicationRepository.findByFarmerIdOrderByApplicationDateDesc(farmerId)).thenReturn(List.of());
        when(farmerTransferRepository.findByFarmerIdOrderByRequestDateDesc(farmerId)).thenReturn(List.of());

        service.permanentDelete(farmerId, true);

        verify(farmerRepository).delete(farmer);
    }
}
