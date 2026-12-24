package com.farmermanagement.notification.dto;

import com.farmermanagement.auth.entity.RoleName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(
            UUID id, UUID userId, String title, String message, String notificationType,
            String relatedEntityType, UUID relatedEntityId, Boolean isRead, LocalDateTime createdAt,
            LocalDateTime deletedAt
    ) {
    }

    public record CreateAnnouncementRequest(
            @NotBlank @Size(max = 150) String title,
            @NotBlank String message,
            RoleName targetRole,
            UUID targetKebeleId,
            UUID targetBankId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
    }

    public record AnnouncementResponse(
            UUID id, String title, String message, UUID createdBy, RoleName targetRole,
            UUID targetKebeleId, UUID targetBankId, LocalDateTime startDate,
            LocalDateTime endDate, LocalDateTime createdAt, boolean isRead, LocalDateTime deletedAt
    ) {
    }
}
