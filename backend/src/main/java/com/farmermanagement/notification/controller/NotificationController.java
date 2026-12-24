package com.farmermanagement.notification.controller;

import com.farmermanagement.notification.dto.NotificationDtos.AnnouncementResponse;
import com.farmermanagement.notification.dto.NotificationDtos.CreateAnnouncementRequest;
import com.farmermanagement.notification.dto.NotificationDtos.NotificationResponse;

import com.farmermanagement.notification.service.NotificationAnnouncementService;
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
public class NotificationController {

    private final NotificationAnnouncementService service;

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> myNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return ResponseEntity.ok(service.myNotifications(unreadOnly));
    }

    @GetMapping("/notifications/trash")
    public ResponseEntity<List<NotificationResponse>> listTrashedNotifications() {
        return ResponseEntity.ok(service.listTrashedNotifications());
    }

    @PatchMapping("/notifications/{id}/read")
    public ResponseEntity<NotificationResponse> markRead(@PathVariable UUID id) {
        return ResponseEntity.ok(service.markNotificationRead(id));
    }

    @PostMapping("/notifications/{id}/trash")
    public ResponseEntity<Void> trashNotification(@PathVariable UUID id) {
        service.moveNotificationToTrash(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notifications/{id}/restore")
    public ResponseEntity<NotificationResponse> restoreNotification(@PathVariable UUID id) {
        return ResponseEntity.ok(service.restoreNotification(id));
    }

    @DeleteMapping("/notifications/{id}/permanent")
    public ResponseEntity<Void> permanentDeleteNotification(@PathVariable UUID id) {
        service.permanentDeleteNotification(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(
            @Valid @RequestBody CreateAnnouncementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createAnnouncement(request));
    }

    @GetMapping("/announcements")
    public ResponseEntity<List<AnnouncementResponse>> listAnnouncements() {
        return ResponseEntity.ok(service.listAnnouncements());
    }

    @GetMapping("/announcements/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<AnnouncementResponse>> listTrashedAnnouncements() {
        return ResponseEntity.ok(service.listTrashedAnnouncements());
    }

    @PostMapping("/announcements/{id}/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> trashAnnouncement(@PathVariable UUID id) {
        service.moveAnnouncementToTrash(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements/{id}/restore")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AnnouncementResponse> restoreAnnouncement(@PathVariable UUID id) {
        return ResponseEntity.ok(service.restoreAnnouncement(id));
    }

    @DeleteMapping("/announcements/{id}/permanent")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> permanentDeleteAnnouncement(@PathVariable UUID id) {
        service.permanentDeleteAnnouncement(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements/{id}/read")
    public ResponseEntity<Void> markAnnouncementRead(@PathVariable UUID id) {
        service.markAnnouncementRead(id);
        return ResponseEntity.noContent().build();
    }
}
