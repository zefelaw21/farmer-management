package com.farmermanagement.notification.repository;

import com.farmermanagement.notification.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
}
