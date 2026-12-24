package com.farmermanagement.loan.repository;

import com.farmermanagement.loan.entity.LoanCollateral;
import com.farmermanagement.loan.entity.LoanCollateralStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LoanCollateralRepository extends JpaRepository<LoanCollateral, UUID> {
    List<LoanCollateral> findByLoanId(UUID loanId);
    List<LoanCollateral> findByLoanIdAndStatus(UUID loanId, LoanCollateralStatus status);
    boolean existsByCollateralAssetIdAndStatus(UUID collateralAssetId, LoanCollateralStatus status);
}
