package com.farmermanagement.collateral.controller;

import com.farmermanagement.collateral.dto.CollateralDtos.*;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.service.CollateralService;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CollateralController {

    private final CollateralService collateralService;

    @PostMapping("/farmers/{farmerId}/collaterals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<CollateralAssetResponse> register(@PathVariable UUID farmerId,
                                                            @Valid @RequestBody RegisterCollateralRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collateralService.register(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/collaterals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<CollateralAssetResponse>> listByFarmer(
            @PathVariable UUID farmerId,
            @RequestParam(required = false) CollateralStatus status) {
        return ResponseEntity.ok(collateralService.listByFarmer(farmerId, status));
    }

    @GetMapping("/farmers/{farmerId}/collaterals/all-properties")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FarmerPropertyCollateralOption>> listAllProperties(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(collateralService.listAllFarmerPropertiesForCollateral(farmerId));
    }

    @PatchMapping("/collaterals/{collateralId}/value")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<CollateralAssetResponse> updateValue(@PathVariable UUID collateralId,
                                                               @Valid @RequestBody UpdateCollateralValueRequest request) {
        return ResponseEntity.ok(collateralService.updateValue(collateralId, request));
    }

    @GetMapping("/collaterals/{collateralId}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<CollateralValueHistoryResponse>> listHistory(@PathVariable UUID collateralId) {
        return ResponseEntity.ok(collateralService.listHistory(collateralId));
    }

    @PostMapping("/collaterals/{collateralId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeCollateral(@PathVariable UUID collateralId,
                                                 @Valid @RequestBody RemoveWithReasonRequest request) {
        collateralService.removeCollateral(collateralId, request);
        return ResponseEntity.noContent().build();
    }
}
