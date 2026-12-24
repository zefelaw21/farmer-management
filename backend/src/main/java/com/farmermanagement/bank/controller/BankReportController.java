package com.farmermanagement.bank.controller;

import com.farmermanagement.bank.dto.BankDtos.*;
import com.farmermanagement.bank.service.BankReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/api/bank-reports")
@RequiredArgsConstructor
public class BankReportController {

    private final BankReportService reportService;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<BankPortfolioReportResponse> summary(@RequestParam(required = false) UUID bankId) {
        return ResponseEntity.ok(reportService.getBankPortfolioReport(bankId));
    }

    @GetMapping("/branches")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<BankBranchesReportResponse> branches(@RequestParam(required = false) UUID bankId) {
        return ResponseEntity.ok(reportService.getBranchesReport(bankId));
    }

    @GetMapping("/overview")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AllBanksOverviewResponse> allBanksOverview() {
        return ResponseEntity.ok(reportService.getAllBanksOverview());
    }
}
