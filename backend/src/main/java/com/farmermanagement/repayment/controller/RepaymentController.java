package com.farmermanagement.repayment.controller;

import com.farmermanagement.repayment.dto.RepaymentDtos.*;
import com.farmermanagement.repayment.service.RepaymentService;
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
public class RepaymentController {

    private final RepaymentService repaymentService;

    @PostMapping("/repayments")
    @PreAuthorize("hasAnyRole('BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<RepaymentResponse> recordRepayment(@Valid @RequestBody RecordRepaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repaymentService.recordRepayment(request));
    }

    @GetMapping("/loans/{loanId}/repayments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<RepaymentResponse>> listByLoan(@PathVariable UUID loanId) {
        return ResponseEntity.ok(repaymentService.listByLoan(loanId));
    }

    @GetMapping("/repayments/{repaymentId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<RepaymentResponse> getRepayment(@PathVariable UUID repaymentId) {
        return ResponseEntity.ok(repaymentService.getRepayment(repaymentId));
    }
}
