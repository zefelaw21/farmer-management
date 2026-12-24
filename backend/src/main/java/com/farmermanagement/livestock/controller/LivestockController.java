package com.farmermanagement.livestock.controller;

import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockEventRequest;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockEventResponse;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockProductRequest;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockProductResponse;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockRequest;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockResponse;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockTypeRequest;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockTypeResponse;

import com.farmermanagement.livestock.entity.Livestock;
import com.farmermanagement.livestock.service.LivestockService;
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
public class LivestockController {

    private final LivestockService livestockService;

    @PostMapping("/livestock-types")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<LivestockTypeResponse> createLivestockType(@Valid @RequestBody LivestockTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(livestockService.createType(request));
    }

    @GetMapping("/livestock-types")
    public ResponseEntity<List<LivestockTypeResponse>> listLivestockTypes() {
        return ResponseEntity.ok(livestockService.listTypes());
    }

    @PostMapping("/farmers/{farmerId}/livestock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LivestockResponse> addLivestock(@PathVariable UUID farmerId,
                                                        @Valid @RequestBody LivestockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(livestockService.addLivestock(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/livestock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LivestockResponse>> listLivestock(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(livestockService.listLivestock(farmerId));
    }

    @PostMapping("/livestock/{livestockId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LivestockEventResponse> addLivestockEvent(@PathVariable UUID livestockId,
                                                                    @Valid @RequestBody LivestockEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(livestockService.addEvent(livestockId, request));
    }

    @GetMapping("/livestock/{livestockId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LivestockEventResponse>> listLivestockEvents(@PathVariable UUID livestockId) {
        return ResponseEntity.ok(livestockService.listEvents(livestockId));
    }

    @PostMapping("/livestock/{livestockId}/products")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LivestockProductResponse> addLivestockProduct(@PathVariable UUID livestockId,
                                                                        @Valid @RequestBody LivestockProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(livestockService.addProduct(livestockId, request));
    }

    @GetMapping("/livestock/{livestockId}/products")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LivestockProductResponse>> listLivestockProducts(@PathVariable UUID livestockId) {
        return ResponseEntity.ok(livestockService.listProducts(livestockId));
    }

    @PutMapping("/livestock/{livestockId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LivestockResponse> updateLivestock(@PathVariable UUID livestockId,
                                                             @Valid @RequestBody LivestockRequest request) {
        return ResponseEntity.ok(livestockService.updateLivestock(livestockId, request));
    }

    @PostMapping("/livestock/{livestockId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeLivestock(@PathVariable UUID livestockId,
                                                @Valid @RequestBody RemoveWithReasonRequest request) {
        livestockService.removeLivestock(livestockId, request);
        return ResponseEntity.noContent().build();
    }
}
