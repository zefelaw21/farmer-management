package com.farmermanagement.audit.controller;

import com.farmermanagement.audit.dto.AuditDtos.AuditLogResponse;
import com.farmermanagement.audit.dto.AuditDtos.BackupRecordRequest;
import com.farmermanagement.audit.dto.AuditDtos.BackupRecordResponse;
import com.farmermanagement.audit.dto.AuditDtos.DashboardSummaryResponse;

import com.farmermanagement.audit.service.BackupAndDashboardService;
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
public class AuditController {

    private final BackupAndDashboardService backupAndDashboardService;

    @PostMapping("/backups")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BackupRecordResponse> createBackup(@Valid @RequestBody BackupRecordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(backupAndDashboardService.createBackupRecord(request));
    }

    @GetMapping("/backups")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<BackupRecordResponse>> listBackups() {
        return ResponseEntity.ok(backupAndDashboardService.listBackups());
    }

    @GetMapping("/backups/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<BackupRecordResponse>> listTrashedBackups() {
        return ResponseEntity.ok(backupAndDashboardService.listTrashedBackups());
    }

    @PostMapping("/backups/{id}/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> trashBackup(@PathVariable UUID id) {
        backupAndDashboardService.moveBackupToTrash(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/backups/{id}/restore")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BackupRecordResponse> restoreBackup(@PathVariable UUID id) {
        return ResponseEntity.ok(backupAndDashboardService.restoreBackup(id));
    }

    @DeleteMapping("/backups/{id}/permanent")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> permanentDeleteBackup(@PathVariable UUID id) {
        backupAndDashboardService.permanentDeleteBackup(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<AuditLogResponse>> listAuditLogs() {
        return ResponseEntity.ok(backupAndDashboardService.listAuditLogs());
    }

    @GetMapping("/audit-logs/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<AuditLogResponse>> listTrashedAuditLogs() {
        return ResponseEntity.ok(backupAndDashboardService.listTrashedAuditLogs());
    }

    @PostMapping("/audit-logs/{id}/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> trashAuditLog(@PathVariable UUID id) {
        backupAndDashboardService.moveAuditLogToTrash(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/audit-logs/{id}/restore")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AuditLogResponse> restoreAuditLog(@PathVariable UUID id) {
        return ResponseEntity.ok(backupAndDashboardService.restoreAuditLog(id));
    }

    @DeleteMapping("/audit-logs/{id}/permanent")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> permanentDeleteAuditLog(@PathVariable UUID id) {
        backupAndDashboardService.permanentDeleteAuditLog(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/dashboard/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<DashboardSummaryResponse> dashboardSummary() {
        return ResponseEntity.ok(backupAndDashboardService.getDashboardSummary());
    }
}
