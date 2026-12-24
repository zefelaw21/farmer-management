package com.farmermanagement.production.controller;

import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.production.dto.ProductionDtos.ProductionRecordRequest;
import com.farmermanagement.production.dto.ProductionDtos.ProductionRecordResponse;

import com.farmermanagement.production.service.ProductionService;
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
public class ProductionController {

    private final ProductionService productionService;

    @PostMapping("/farmers/{farmerId}/production-records")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<ProductionRecordResponse> recordProduction(@PathVariable UUID farmerId,
                                                                     @Valid @RequestBody ProductionRecordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productionService.recordProduction(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/production-records")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<ProductionRecordResponse>> listProduction(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(productionService.listProduction(farmerId));
    }

    @PutMapping("/production-records/{recordId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<ProductionRecordResponse> updateProduction(@PathVariable UUID recordId,
                                                                     @Valid @RequestBody ProductionRecordRequest request) {
        return ResponseEntity.ok(productionService.updateProduction(recordId, request));
    }

    @PostMapping("/production-records/{recordId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeProduction(@PathVariable UUID recordId,
                                                 @Valid @RequestBody RemoveWithReasonRequest request) {
        productionService.removeProduction(recordId, request);
        return ResponseEntity.noContent().build();
    }
}
