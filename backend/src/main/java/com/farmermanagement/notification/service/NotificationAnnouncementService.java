package com.farmermanagement.notification.service;

import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.notification.dto.NotificationDtos.*;
import com.farmermanagement.notification.entity.Announcement;
import com.farmermanagement.notification.entity.AnnouncementRead;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.AnnouncementReadRepository;
import com.farmermanagement.notification.repository.AnnouncementRepository;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationAnnouncementService {

    private final NotificationRepository notificationRepository;
    private final AnnouncementRepository announcementRepository;
    private final AnnouncementReadRepository announcementReadRepository;
    private final BankRepository bankRepository;
    private final BankOfficerProfileRepository officerProfileRepository;
    private final DaAssignmentRepository daAssignmentRepository;
    private final KebeleRepository kebeleRepository;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;

    @Transactional(readOnly = true)
    public List<NotificationResponse> myNotifications(boolean unreadOnly) {
        UUID userId = securityUtils.currentUserId();
        List<Notification> rows = unreadOnly
                ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return rows.stream()
                .filter(n -> !Boolean.TRUE.equals(n.getIsDeleted()))
                .map(this::toNotificationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listTrashedNotifications() {
        UUID userId = securityUtils.currentUserId();
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(n -> Boolean.TRUE.equals(n.getIsDeleted()))
                .sorted((a, b) -> compareDatesDesc(a.getDeletedAt(), b.getDeletedAt()))
                .map(this::toNotificationResponse)
                .toList();
    }

    @Transactional
    public NotificationResponse markNotificationRead(UUID notificationId) {
        Notification notification = requireOwnedNotification(notificationId);
        notification.setIsRead(true);
        return toNotificationResponse(notificationRepository.save(notification));
    }

    @Transactional
    public void moveNotificationToTrash(UUID notificationId) {
        Notification notification = requireOwnedNotification(notificationId);
        notification.setIsDeleted(true);
        notification.setDeletedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public NotificationResponse restoreNotification(UUID notificationId) {
        Notification notification = requireOwnedNotification(notificationId);
        notification.setIsDeleted(false);
        notification.setDeletedAt(null);
        return toNotificationResponse(notificationRepository.save(notification));
    }

    @Transactional
    public void permanentDeleteNotification(UUID notificationId) {
        Notification notification = requireOwnedNotification(notificationId);
        notificationRepository.delete(notification);
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(CreateAnnouncementRequest req) {
        if (req.startDate() != null && req.endDate() != null && req.endDate().isBefore(req.startDate())) {
            throw new BusinessRuleException("Announcement end date cannot be before start date");
        }
        if (req.targetBankId() != null && !bankRepository.existsById(req.targetBankId())) {
            throw new ResourceNotFoundException("Bank not found: " + req.targetBankId());
        }
        Kebele kebele = req.targetKebeleId() != null ? scopeService.requireKebele(req.targetKebeleId()) : null;

        Announcement saved = announcementRepository.save(Announcement.builder()
                .title(req.title())
                .message(req.message())
                .createdBy(securityUtils.currentUser())
                .targetRole(req.targetRole())
                .targetKebele(kebele)
                .targetBankId(req.targetBankId())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .build());
        return toAnnouncementResponse(saved, false);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listAnnouncements() {
        UUID userId = securityUtils.currentUserId();
        boolean isSuperAdmin = securityUtils.hasRole(RoleName.SUPER_ADMIN);
        LocalDateTime now = LocalDateTime.now();
        UUID assignedKebeleId = isSuperAdmin ? null : daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(userId)
                .map(a -> a.getKebele().getId())
                .or(() -> kebeleRepository.findByCurrentDaUserId(userId).map(Kebele::getId))
                .orElse(null);
        UUID assignedBankId = isSuperAdmin ? null : officerProfileRepository.findByUserIdAndIsActiveTrue(userId)
                .map(p -> p.getBank().getId())
                .orElse(null);

        return announcementRepository.findAll().stream()
                .filter(a -> !Boolean.TRUE.equals(a.getIsDeleted()))
                .filter(a -> isSuperAdmin || isAnnouncementVisibleToUser(a, now, assignedKebeleId, assignedBankId))
                .map(a -> toAnnouncementResponse(a,
                        announcementReadRepository.existsByAnnouncementIdAndUserId(a.getId(), userId)))
                .toList();
    }

    private boolean isAnnouncementVisibleToUser(Announcement a, LocalDateTime now,
                                                UUID assignedKebeleId, UUID assignedBankId) {
        if (a.getStartDate() != null && now.isBefore(a.getStartDate())) {
            return false;
        }
        if (a.getEndDate() != null && now.isAfter(a.getEndDate())) {
            return false;
        }
        if (a.getTargetRole() != null && !securityUtils.hasRole(a.getTargetRole())) {
            return false;
        }
        if (a.getTargetKebele() != null
                && (assignedKebeleId == null || !assignedKebeleId.equals(a.getTargetKebele().getId()))) {
            return false;
        }
        if (a.getTargetBankId() != null
                && (assignedBankId == null || !assignedBankId.equals(a.getTargetBankId()))) {
            return false;
        }
        return true;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listTrashedAnnouncements() {
        UUID userId = securityUtils.currentUserId();
        return announcementRepository.findAll().stream()
                .filter(a -> Boolean.TRUE.equals(a.getIsDeleted()))
                .sorted((a, b) -> compareDatesDesc(a.getDeletedAt(), b.getDeletedAt()))
                .map(a -> toAnnouncementResponse(a,
                        announcementReadRepository.existsByAnnouncementIdAndUserId(a.getId(), userId)))
                .toList();
    }

    @Transactional
    public void moveAnnouncementToTrash(UUID announcementId) {
        Announcement announcement = requireAnnouncement(announcementId);
        announcement.setIsDeleted(true);
        announcement.setDeletedAt(LocalDateTime.now());
        announcementRepository.save(announcement);
    }

    @Transactional
    public AnnouncementResponse restoreAnnouncement(UUID announcementId) {
        Announcement announcement = requireAnnouncement(announcementId);
        announcement.setIsDeleted(false);
        announcement.setDeletedAt(null);
        Announcement saved = announcementRepository.save(announcement);
        boolean isRead = announcementReadRepository.existsByAnnouncementIdAndUserId(
                announcementId, securityUtils.currentUserId());
        return toAnnouncementResponse(saved, isRead);
    }

    @Transactional
    public void permanentDeleteAnnouncement(UUID announcementId) {
        Announcement announcement = requireAnnouncement(announcementId);
        announcementReadRepository.deleteByAnnouncementId(announcementId);
        announcementRepository.delete(announcement);
    }

    @Transactional
    public void markAnnouncementRead(UUID announcementId) {
        Announcement announcement = requireAnnouncement(announcementId);
        User user = securityUtils.currentUser();
        if (!announcementReadRepository.existsByAnnouncementIdAndUserId(announcementId, user.getId())) {
            announcementReadRepository.save(AnnouncementRead.builder()
                    .announcement(announcement)
                    .user(user)
                    .readAt(LocalDateTime.now())
                    .build());
        }
    }

    private Notification requireOwnedNotification(UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        if (!notification.getUser().getId().equals(securityUtils.currentUserId())) {
            throw new ForbiddenOperationException("Cannot access another user's notification");
        }
        return notification;
    }

    private Announcement requireAnnouncement(UUID announcementId) {
        return announcementRepository.findById(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found: " + announcementId));
    }

    private int compareDatesDesc(LocalDateTime a, LocalDateTime b) {
        if (a == null && b == null) return 0;
        if (a == null) return 1;
        if (b == null) return -1;
        return b.compareTo(a);
    }

    private NotificationResponse toNotificationResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getUser().getId(), n.getTitle(), n.getMessage(),
                n.getNotificationType(), n.getRelatedEntityType(), n.getRelatedEntityId(),
                n.getIsRead(), n.getCreatedAt(), n.getDeletedAt());
    }

    private AnnouncementResponse toAnnouncementResponse(Announcement a, boolean isRead) {
        return new AnnouncementResponse(a.getId(), a.getTitle(), a.getMessage(),
                a.getCreatedBy() != null ? a.getCreatedBy().getId() : null,
                a.getTargetRole(),
                a.getTargetKebele() != null ? a.getTargetKebele().getId() : null,
                a.getTargetBankId(),
                a.getStartDate(), a.getEndDate(), a.getCreatedAt(), isRead, a.getDeletedAt());
    }
}
