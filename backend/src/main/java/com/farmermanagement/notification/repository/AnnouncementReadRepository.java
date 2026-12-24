package com.farmermanagement.notification.repository;

import com.farmermanagement.notification.entity.AnnouncementRead;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AnnouncementReadRepository extends JpaRepository<AnnouncementRead, UUID> {
    boolean existsByAnnouncementIdAndUserId(UUID announcementId, UUID userId);
    void deleteByAnnouncementId(UUID announcementId);
}
