package com.farmermanagement.beekeeping.controller;

import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveEventRequest;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveEventResponse;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveRequest;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.BeehiveResponse;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.HoneyProductionRequest;
import com.farmermanagement.beekeeping.dto.BeekeepingDtos.HoneyProductionResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;

import com.farmermanagement.beekeeping.service.BeekeepingService;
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
public class BeekeepingController {

    private final BeekeepingService beekeepingService;

    @PostMapping("/farmers/{farmerId}/beehives")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<BeehiveResponse> addBeehive(@PathVariable UUID farmerId,
                                                    @Valid @RequestBody BeehiveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(beekeepingService.addBeehive(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/beehives")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<BeehiveResponse>> listBeehives(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(beekeepingService.listBeehives(farmerId));
    }

    @PostMapping("/beehives/{beehiveId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<BeehiveEventResponse> addBeehiveEvent(@PathVariable UUID beehiveId,
                                                                @Valid @RequestBody BeehiveEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(beekeepingService.addBeehiveEvent(beehiveId, request));
    }

    @GetMapping("/beehives/{beehiveId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<BeehiveEventResponse>> listBeehiveEvents(@PathVariable UUID beehiveId) {
        return ResponseEntity.ok(beekeepingService.listBeehiveEvents(beehiveId));
    }

    @PostMapping("/beehives/{beehiveId}/honey-production")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<HoneyProductionResponse> addHoneyProduction(@PathVariable UUID beehiveId,
                                                                      @Valid @RequestBody HoneyProductionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(beekeepingService.addHoneyProduction(beehiveId, request));
    }

    @GetMapping("/beehives/{beehiveId}/honey-production")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<HoneyProductionResponse>> listHoneyProduction(@PathVariable UUID beehiveId) {
        return ResponseEntity.ok(beekeepingService.listHoneyProduction(beehiveId));
    }

    @PutMapping("/beehives/{beehiveId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<BeehiveResponse> updateBeehive(@PathVariable UUID beehiveId,
                                                         @Valid @RequestBody BeehiveRequest request) {
        return ResponseEntity.ok(beekeepingService.updateBeehive(beehiveId, request));
    }

    @PostMapping("/beehives/{beehiveId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeBeehive(@PathVariable UUID beehiveId,
                                              @Valid @RequestBody RemoveWithReasonRequest request) {
        beekeepingService.removeBeehive(beehiveId, request);
        return ResponseEntity.noContent().build();
    }
}
