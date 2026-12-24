package com.farmermanagement.transfer.controller;

import com.farmermanagement.transfer.dto.TransferDtos.RequestTransferRequest;
import com.farmermanagement.transfer.dto.TransferDtos.TransferResponse;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.transfer.service.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<TransferResponse> requestTransfer(@Valid @RequestBody RequestTransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.requestTransfer(request));
    }

    @PostMapping("/{transferId}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<TransferResponse> approve(@PathVariable UUID transferId) {
        return ResponseEntity.ok(transferService.approveTransfer(transferId));
    }

    @PostMapping("/{transferId}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<TransferResponse> reject(@PathVariable UUID transferId) {
        return ResponseEntity.ok(transferService.rejectTransfer(transferId));
    }

    @GetMapping("/kebele")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<List<TransferResponse>> listForCurrentScope() {
        return ResponseEntity.ok(transferService.listForCurrentScope());
    }

    @GetMapping("/farmer/{farmerId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<List<TransferResponse>> listByFarmer(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(transferService.listByFarmer(farmerId));
    }
}
