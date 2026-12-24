package com.farmermanagement.location.controller;

import com.farmermanagement.location.dto.LocationDtos.*;
import com.farmermanagement.location.service.LocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    @PostMapping("/regions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RegionResponse> createRegion(@Valid @RequestBody CreateRegionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createRegion(request));
    }

    @GetMapping("/regions")
    public ResponseEntity<List<RegionResponse>> listRegions() {
        return ResponseEntity.ok(locationService.listRegions());
    }

    @PostMapping("/zones")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ZoneResponse> createZone(@Valid @RequestBody CreateZoneRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createZone(request));
    }

    @GetMapping("/zones")
    public ResponseEntity<List<ZoneResponse>> listZones(@RequestParam(required = false) UUID regionId) {
        return ResponseEntity.ok(locationService.listZones(regionId));
    }

    @PostMapping("/woredas")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<WoredaResponse> createWoreda(@Valid @RequestBody CreateWoredaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createWoreda(request));
    }

    @GetMapping("/woredas")
    public ResponseEntity<List<WoredaResponse>> listWoredas(@RequestParam(required = false) UUID zoneId) {
        return ResponseEntity.ok(locationService.listWoredas(zoneId));
    }

    @PostMapping("/kebeles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<KebeleResponse> createKebele(@Valid @RequestBody CreateKebeleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createKebele(request));
    }

    @GetMapping("/kebeles")
    public ResponseEntity<List<KebeleResponse>> listKebeles(@RequestParam(required = false) UUID woredaId) {
        return ResponseEntity.ok(locationService.listKebeles(woredaId));
    }

    @PostMapping("/da-assignments")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<DaAssignmentResponse> assignDa(@Valid @RequestBody AssignDaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.assignDa(request));
    }

    @GetMapping("/kebeles/{kebeleId}/da-assignments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<List<DaAssignmentResponse>> listDaAssignments(@PathVariable UUID kebeleId) {
        return ResponseEntity.ok(locationService.listDaAssignments(kebeleId));
    }
}
