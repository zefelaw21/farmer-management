package com.farmermanagement.loan.controller;

import com.farmermanagement.loan.dto.LoanDtos.*;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @PostMapping
    @PreAuthorize("hasAnyRole('BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<LoanResponse> create(@Valid @RequestBody CreateLoanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loanService.createLoan(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LoanResponse>> list(
            @RequestParam(required = false) LoanStatus status,
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID farmerId) {
        return ResponseEntity.ok(loanService.listLoans(status, branchId, farmerId));
    }

    @GetMapping("/{loanId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<LoanResponse> get(@PathVariable UUID loanId) {
        return ResponseEntity.ok(loanService.getLoan(loanId));
    }

    @GetMapping("/{loanId}/schedule")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LoanScheduleResponse>> schedule(@PathVariable UUID loanId) {
        return ResponseEntity.ok(loanService.getSchedule(loanId));
    }

    @GetMapping("/{loanId}/collaterals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LoanCollateralResponse>> collaterals(@PathVariable UUID loanId) {
        return ResponseEntity.ok(loanService.getCollaterals(loanId));
    }

    @PatchMapping("/{loanId}/default")
    @PreAuthorize("hasRole('BANK_SUPER_OFFICER')")
    public ResponseEntity<LoanResponse> markDefaulted(@PathVariable UUID loanId) {
        return ResponseEntity.ok(loanService.markDefaulted(loanId));
    }
}
