package com.farmermanagement.family.controller;

import com.farmermanagement.family.dto.FamilyDtos.*;
import com.farmermanagement.family.service.FamilyService;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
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
public class FamilyController {

    private final FamilyService familyService;

    @PostMapping("/farmers/{farmerId}/family-members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FamilyMemberResponse> addMember(@PathVariable UUID farmerId,
                                                          @Valid @RequestBody FamilyMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(familyService.addMember(farmerId, request));
    }

    @GetMapping("/farmers/{farmerId}/family-members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FamilyMemberResponse>> listMembers(@PathVariable UUID farmerId) {
        return ResponseEntity.ok(familyService.listMembers(farmerId));
    }

    @PostMapping("/family-members/{memberId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FamilyEventResponse> addEvent(@PathVariable UUID memberId,
                                                        @Valid @RequestBody FamilyEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(familyService.addEvent(memberId, request));
    }

    @GetMapping("/family-members/{memberId}/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FamilyEventResponse>> listEvents(@PathVariable UUID memberId) {
        return ResponseEntity.ok(familyService.listEvents(memberId));
    }

    @PutMapping("/family-members/{memberId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FamilyMemberResponse> updateMember(@PathVariable UUID memberId,
                                                             @Valid @RequestBody FamilyMemberRequest request) {
        return ResponseEntity.ok(familyService.updateMember(memberId, request));
    }

    @PostMapping("/family-members/{memberId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeMember(@PathVariable UUID memberId,
                                             @Valid @RequestBody RemoveWithReasonRequest request) {
        familyService.removeMember(memberId, request);
        return ResponseEntity.noContent().build();
    }
}
