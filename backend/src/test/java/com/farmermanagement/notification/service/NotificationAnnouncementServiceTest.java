package com.farmermanagement.notification.service;

import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.notification.dto.NotificationDtos.AnnouncementResponse;
import com.farmermanagement.notification.dto.NotificationDtos.CreateAnnouncementRequest;
import com.farmermanagement.notification.entity.Announcement;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.AnnouncementReadRepository;
import com.farmermanagement.notification.repository.AnnouncementRepository;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationAnnouncementServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private AnnouncementRepository announcementRepository;
    @Mock private AnnouncementReadRepository announcementReadRepository;
    @Mock private BankRepository bankRepository;
    @Mock private BankOfficerProfileRepository officerProfileRepository;
    @Mock private DaAssignmentRepository daAssignmentRepository;
    @Mock private KebeleRepository kebeleRepository;
    @Mock private AccessScopeService scopeService;
    @Mock private SecurityUtils securityUtils;

    @InjectMocks
    private NotificationAnnouncementService service;

    @Test
    void createAnnouncementRejectsEndDateBeforeStartDate() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        LocalDateTime end = LocalDateTime.now().plusDays(1);
        CreateAnnouncementRequest req = new CreateAnnouncementRequest(
                "Title", "Message", RoleName.DA, null, null, start, end);

        assertThrows(BusinessRuleException.class, () -> service.createAnnouncement(req));
    }

    @Test
    void listAnnouncementsFiltersByRoleKebeleBankAndActiveWindowForNonAdmin() {
        UUID userId = UUID.randomUUID();
        UUID myKebeleId = UUID.randomUUID();
        UUID otherKebeleId = UUID.randomUUID();
        UUID myBankId = UUID.randomUUID();
        UUID otherBankId = UUID.randomUUID();
        Kebele myKebele = Kebele.builder().id(myKebeleId).build();
        Kebele otherKebele = Kebele.builder().id(otherKebeleId).build();
        Bank myBank = Bank.builder().id(myBankId).build();
        BankOfficerProfile profile = BankOfficerProfile.builder().bank(myBank).build();

        Announcement visible = Announcement.builder()
                .id(UUID.randomUUID()).title("Visible").message("Hi")
                .targetRole(RoleName.DA).targetKebele(myKebele).targetBankId(myBankId)
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(1))
                .isDeleted(false)
                .build();
        Announcement wrongRole = Announcement.builder()
                .id(UUID.randomUUID()).title("Wrong Role").message("No")
                .targetRole(RoleName.BANK_SUB_OFFICER).isDeleted(false).build();
        Announcement wrongKebele = Announcement.builder()
                .id(UUID.randomUUID()).title("Wrong Kebele").message("No")
                .targetKebele(otherKebele).isDeleted(false).build();
        Announcement wrongBank = Announcement.builder()
                .id(UUID.randomUUID()).title("Wrong Bank").message("No")
                .targetBankId(otherBankId).isDeleted(false).build();
        Announcement expired = Announcement.builder()
                .id(UUID.randomUUID()).title("Expired").message("No")
                .endDate(LocalDateTime.now().minusHours(1)).isDeleted(false).build();
        Announcement future = Announcement.builder()
                .id(UUID.randomUUID()).title("Future").message("No")
                .startDate(LocalDateTime.now().plusHours(2)).isDeleted(false).build();
        Announcement trashed = Announcement.builder()
                .id(UUID.randomUUID()).title("Trashed").message("No")
                .isDeleted(true).build();

        when(securityUtils.currentUserId()).thenReturn(userId);
        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(false);
        when(securityUtils.hasRole(RoleName.DA)).thenReturn(true);
        when(securityUtils.hasRole(RoleName.BANK_SUB_OFFICER)).thenReturn(false);
        when(daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(userId)).thenReturn(Optional.empty());
        when(kebeleRepository.findByCurrentDaUserId(userId)).thenReturn(Optional.of(myKebele));
        when(officerProfileRepository.findByUserIdAndIsActiveTrue(userId)).thenReturn(Optional.of(profile));
        when(announcementRepository.findAll()).thenReturn(List.of(
                visible, wrongRole, wrongKebele, wrongBank, expired, future, trashed));
        when(announcementReadRepository.existsByAnnouncementIdAndUserId(visible.getId(), userId)).thenReturn(true);

        List<AnnouncementResponse> res = service.listAnnouncements();

        assertEquals(1, res.size());
        assertEquals("Visible", res.get(0).title());
        assertTrue(res.get(0).isRead());
    }

    @Test
    void trashRestoreAndPermanentDeleteNotificationWorkCorrectly() {
        UUID userId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();
        User owner = User.builder().id(userId).build();
        Notification notif = Notification.builder()
                .id(notifId).user(owner).title("Test").message("Msg").isRead(false).isDeleted(false).build();

        when(securityUtils.currentUserId()).thenReturn(userId);
        when(notificationRepository.findById(notifId)).thenReturn(Optional.of(notif));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        service.moveNotificationToTrash(notifId);
        assertTrue(notif.getIsDeleted());
        assertNotNull(notif.getDeletedAt());

        service.restoreNotification(notifId);
        assertFalse(notif.getIsDeleted());
        assertNull(notif.getDeletedAt());

        service.permanentDeleteNotification(notifId);
        verify(notificationRepository).delete(notif);
    }
}
