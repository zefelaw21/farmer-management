package com.farmermanagement.asset.controller;

import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetPhotoRequest;
import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetPhotoResponse;
import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetRequest;
import com.farmermanagement.asset.dto.OtherAssetDtos.OtherAssetResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;

import com.farmermanagement.asset.service.OtherAssetService;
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
public class OtherAssetController {

    private final OtherAssetService otherAssetService;

    @PostMapping("/farmers/{farmerId}/other-assets")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<OtherAssetResponse> addOtherAsset(@PathVariable UUID farmerId,
                                                            @Valid @RequestBody OtherAssetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(otherAssetService.addOtherAsset(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/other-assets")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<OtherAssetResponse>> listOtherAssets(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(otherAssetService.listOtherAssets(farmerId));
    }

    @PostMapping("/other-assets/{assetId}/photos")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<OtherAssetPhotoResponse> addOtherAssetPhoto(@PathVariable UUID assetId,
                                                                      @Valid @RequestBody OtherAssetPhotoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(otherAssetService.addOtherAssetPhoto(assetId, request));
    }

    @GetMapping("/other-assets/{assetId}/photos")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<OtherAssetPhotoResponse>> listOtherAssetPhotos(@PathVariable UUID assetId) {
        return ResponseEntity.ok(otherAssetService.listOtherAssetPhotos(assetId));
    }

    @PutMapping("/other-assets/{assetId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<OtherAssetResponse> updateOtherAsset(@PathVariable UUID assetId,
                                                               @Valid @RequestBody OtherAssetRequest request) {
        return ResponseEntity.ok(otherAssetService.updateOtherAsset(assetId, request));
    }

    @PostMapping("/other-assets/{assetId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeOtherAsset(@PathVariable UUID assetId,
                                                 @Valid @RequestBody RemoveWithReasonRequest request) {
        otherAssetService.removeOtherAsset(assetId, request);
        return ResponseEntity.noContent().build();
    }
}
