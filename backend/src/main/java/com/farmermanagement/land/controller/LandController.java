package com.farmermanagement.land.controller;

import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.land.dto.LandDtos.LandCropRequest;
import com.farmermanagement.land.dto.LandDtos.LandCropResponse;
import com.farmermanagement.land.dto.LandDtos.LandDocumentRequest;
import com.farmermanagement.land.dto.LandDtos.LandDocumentResponse;
import com.farmermanagement.land.dto.LandDtos.LandEventRequest;
import com.farmermanagement.land.dto.LandDtos.LandPlotRequest;
import com.farmermanagement.land.dto.LandDtos.LandPlotResponse;

import com.farmermanagement.land.service.LandService;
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
public class LandController {

    private final LandService landService;

    @PostMapping("/farmers/{farmerId}/land-plots")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LandPlotResponse> createLandPlot(@PathVariable UUID farmerId,
                                                           @Valid @RequestBody LandPlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landService.createLandPlot(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/land-plots")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LandPlotResponse>> listLandPlots(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(landService.listLandPlots(farmerId));
    }

    @PostMapping("/land-plots/{plotId}/crops")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LandCropResponse> addCrop(@PathVariable UUID plotId,
                                                    @Valid @RequestBody LandCropRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landService.addCrop(plotId, request));
    }

    @GetMapping("/land-plots/{plotId}/crops")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LandCropResponse>> listCrops(@PathVariable UUID plotId) {
        return ResponseEntity.ok(landService.listCrops(plotId));
    }

    @PostMapping("/land-plots/{plotId}/documents")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LandDocumentResponse> addDocument(@PathVariable UUID plotId,
                                                            @Valid @RequestBody LandDocumentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landService.addDocument(plotId, request));
    }

    @GetMapping("/land-plots/{plotId}/documents")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<LandDocumentResponse>> listDocuments(@PathVariable UUID plotId) {
        return ResponseEntity.ok(landService.listDocuments(plotId));
    }

    @PutMapping("/land-plots/{plotId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LandPlotResponse> updateLandPlot(@PathVariable UUID plotId,
                                                           @Valid @RequestBody LandPlotRequest request) {
        return ResponseEntity.ok(landService.updateLandPlot(plotId, request));
    }

    @PostMapping("/land-plots/{plotId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<LandPlotResponse> recordLandEvent(@PathVariable UUID plotId,
                                                            @Valid @RequestBody LandEventRequest request) {
        return ResponseEntity.ok(landService.recordLandEvent(plotId, request));
    }

    @PostMapping("/land-plots/{plotId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeLandPlot(@PathVariable UUID plotId,
                                               @Valid @RequestBody RemoveWithReasonRequest request) {
        landService.removeLandPlot(plotId, request);
        return ResponseEntity.noContent().build();
    }
}
