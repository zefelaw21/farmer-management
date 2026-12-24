package com.farmermanagement.bank.controller;

import com.farmermanagement.bank.dto.BankDtos.*;
import com.farmermanagement.bank.service.BankService;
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
public class BankController {

    private final BankService bankService;

    @PostMapping("/banks")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BankResponse> createBank(@Valid @RequestBody CreateBankRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bankService.createBank(request));
    }

    @GetMapping("/banks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<BankResponse>> listBanks() {
        return ResponseEntity.ok(bankService.listBanks());
    }

    @GetMapping("/banks/{bankId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<BankResponse> getBank(@PathVariable UUID bankId) {
        return ResponseEntity.ok(bankService.getBank(bankId));
    }

    @PutMapping("/banks/{bankId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BankResponse> updateBank(@PathVariable UUID bankId,
                                                   @Valid @RequestBody UpdateBankRequest request) {
        return ResponseEntity.ok(bankService.updateBank(bankId, request));
    }

    @PatchMapping("/banks/{bankId}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BankResponse> updateBankStatus(@PathVariable UUID bankId,
                                                         @Valid @RequestBody UpdateActiveStatusRequest request) {
        return ResponseEntity.ok(bankService.updateBankStatus(bankId, request.isActive()));
    }

    @PostMapping("/banks/{bankId}/branches")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER')")
    public ResponseEntity<BranchResponse> createBranch(@PathVariable UUID bankId,
                                                       @Valid @RequestBody CreateBranchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bankService.createBranch(bankId, request));
    }

    @GetMapping("/banks/{bankId}/branches")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<BranchResponse>> listBranches(@PathVariable UUID bankId) {
        return ResponseEntity.ok(bankService.listBranches(bankId));
    }

    @PutMapping("/banks/branches/{branchId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER')")
    public ResponseEntity<BranchResponse> updateBranch(@PathVariable UUID branchId,
                                                       @Valid @RequestBody UpdateBranchRequest request) {
        return ResponseEntity.ok(bankService.updateBranch(branchId, request));
    }

    @PatchMapping("/banks/branches/{branchId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER')")
    public ResponseEntity<BranchResponse> updateBranchStatus(@PathVariable UUID branchId,
                                                             @Valid @RequestBody UpdateActiveStatusRequest request) {
        return ResponseEntity.ok(bankService.updateBranchStatus(branchId, request.isActive()));
    }

    @PostMapping("/bank-officers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER')")
    public ResponseEntity<BankOfficerResponse> assignOfficer(@Valid @RequestBody AssignOfficerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bankService.assignOfficer(request));
    }

    @GetMapping("/bank-officers/available")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER')")
    public ResponseEntity<List<AvailableBankOfficerCandidateResponse>> listAvailableCandidates() {
        return ResponseEntity.ok(bankService.listAvailableOfficerCandidates());
    }

    @GetMapping("/banks/{bankId}/officers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<BankOfficerResponse>> listOfficers(@PathVariable UUID bankId) {
        return ResponseEntity.ok(bankService.listOfficers(bankId));
    }

    @GetMapping("/bank-officers/me")
    @PreAuthorize("hasAnyRole('BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<BankOfficerResponse> myProfile() {
        return ResponseEntity.ok(bankService.myProfile());
    }

    @PatchMapping("/bank-officers/{profileId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER')")
    public ResponseEntity<BankOfficerResponse> updateOfficerStatus(
            @PathVariable UUID profileId,
            @Valid @RequestBody UpdateActiveStatusRequest request) {
        return ResponseEntity.ok(bankService.updateOfficerStatus(profileId, request.isActive()));
    }
}
