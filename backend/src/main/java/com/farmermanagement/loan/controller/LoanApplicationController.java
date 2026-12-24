package com.farmermanagement.loan.controller;

import com.farmermanagement.loan.dto.LoanDtos.*;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.service.LoanApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/loan-applications")
@RequiredArgsConstructor
public class LoanApplicationController {

    private final LoanApplicationService applicationService;

    @GetMapping("/farmer-search")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<BankFarmerSearchResponse> searchFarmer(@RequestParam String farmerCode) {
        return ResponseEntity.ok(applicationService.searchFarmerByCode(farmerCode));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<LoanApplicationResponse> submit(@Valid @RequestBody SubmitLoanApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.submit(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LoanApplicationResponse>> list(
            @RequestParam(required = false) LoanApplicationStatus status,
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID farmerId) {
        return ResponseEntity.ok(applicationService.list(status, branchId, farmerId));
    }

    @GetMapping("/{applicationId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<LoanApplicationResponse> get(@PathVariable UUID applicationId) {
        return ResponseEntity.ok(applicationService.get(applicationId));
    }

    @PostMapping("/{applicationId}/approve")
    @PreAuthorize("hasAnyRole('BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<LoanApplicationResponse> approve(@PathVariable UUID applicationId) {
        return ResponseEntity.ok(applicationService.approve(applicationId));
    }

    @PostMapping("/{applicationId}/reject")
    @PreAuthorize("hasAnyRole('BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<LoanApplicationResponse> reject(@PathVariable UUID applicationId,
                                                          @Valid @RequestBody RejectLoanApplicationRequest request) {
        return ResponseEntity.ok(applicationService.reject(applicationId, request));
    }
}
