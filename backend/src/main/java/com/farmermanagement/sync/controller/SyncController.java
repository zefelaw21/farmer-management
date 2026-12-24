package com.farmermanagement.sync.controller;

import com.farmermanagement.sync.dto.SyncDtos.SyncRecordRequest;
import com.farmermanagement.sync.dto.SyncDtos.SyncRecordResponse;
import com.farmermanagement.sync.dto.SyncDtos.SyncRecordUpdateRequest;

import com.farmermanagement.sync.entity.SyncStatus;
import com.farmermanagement.sync.service.SyncService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
public class SyncController {

    private final SyncService syncService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<SyncRecordResponse> queueSync(@Valid @RequestBody SyncRecordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(syncService.queueRecord(request));
    }

    @PatchMapping("/{syncId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<SyncRecordResponse> updateSyncStatus(@PathVariable UUID syncId,
                                                               @Valid @RequestBody SyncRecordUpdateRequest request) {
        return ResponseEntity.ok(syncService.updateStatus(syncId, request));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<List<SyncRecordResponse>> listMyPending() {
        return ResponseEntity.ok(syncService.listPendingForCurrentUser());
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<SyncRecordResponse>> listAllSync(@RequestParam(required = false) SyncStatus status) {
        return ResponseEntity.ok(syncService.listAll(status));
    }
}
