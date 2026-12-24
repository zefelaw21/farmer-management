package com.farmermanagement.farmer.controller;

import com.farmermanagement.farmer.dto.FarmerDtos.FarmerReadOnlyViewResponse;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmer-view")
@RequiredArgsConstructor
public class FarmerViewController {

    private final FarmerLookupService lookupService;

    @GetMapping("/{farmerCode}")
    public ResponseEntity<FarmerReadOnlyViewResponse> viewByFarmerCode(@PathVariable String farmerCode) {
        return ResponseEntity.ok(lookupService.readOnlyView(farmerCode));
    }
}
