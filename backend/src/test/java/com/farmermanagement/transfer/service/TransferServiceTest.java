package com.farmermanagement.transfer.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.transfer.dto.TransferDtos.TransferResponse;
import com.farmermanagement.transfer.entity.FarmerTransfer;
import com.farmermanagement.transfer.entity.TransferStatus;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import com.farmermanagement.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private FarmerTransferRepository transferRepository;
    @Mock
    private FarmerRepository farmerRepository;
    @Mock
    private FarmerIdentifierRepository identifierRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private FarmerRegistrationService farmerService;
    @Mock
    private AccessScopeService scopeService;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private TransferService transferService;

    @Test
    void approveTransferPreservesUuidMarksOldIdentifierTransferredIssuesNewCodeAndNotifies() {
        UUID farmerId = UUID.randomUUID();
        User oldDa = User.builder().id(UUID.randomUUID()).username("oldda").build();
        User newDa = User.builder().id(UUID.randomUUID()).username("newda").build();
        Kebele oldKebele = Kebele.builder().id(UUID.randomUUID()).name("Old").kebeleCode("KB01").build();
        Kebele newKebele = Kebele.builder().id(UUID.randomUUID()).name("New").kebeleCode("KB02").build();
        Farmer farmer = Farmer.builder().id(farmerId).firstName("Alemu").currentKebele(oldKebele).build();

        FarmerIdentifier oldId = FarmerIdentifier.builder()
                .id(UUID.randomUUID()).farmer(farmer).kebele(oldKebele)
                .sequenceNumber(1L).farmerCode("FARMER-KB01-ET-0001")
                .status(FarmerIdentifierStatus.ACTIVE).isCurrent(true).build();
        FarmerIdentifier newId = FarmerIdentifier.builder()
                .id(UUID.randomUUID()).farmer(farmer).kebele(newKebele)
                .sequenceNumber(1L).farmerCode("FARMER-KB02-ET-0001")
                .status(FarmerIdentifierStatus.ACTIVE).isCurrent(true).build();

        FarmerTransfer pending = FarmerTransfer.builder()
                .id(UUID.randomUUID()).farmer(farmer).oldKebele(oldKebele).newKebele(newKebele)
                .oldDa(oldDa).newDa(newDa).requestedBy(oldDa).requestDate(LocalDateTime.now())
                .status(TransferStatus.PENDING).build();

        when(transferRepository.findById(pending.getId())).thenReturn(Optional.of(pending));
        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(false);
        when(securityUtils.currentUser()).thenReturn(newDa);
        when(identifierRepository.findByFarmerIdAndIsCurrentTrue(farmerId)).thenReturn(Optional.of(oldId));
        when(farmerService.issueIdentifier(farmer, newKebele)).thenReturn(newId);
        when(transferRepository.save(any(FarmerTransfer.class))).thenAnswer(inv -> inv.getArgument(0));

        TransferResponse response = transferService.approveTransfer(pending.getId());

        assertEquals(farmerId, farmer.getId());
        assertEquals(newKebele, farmer.getCurrentKebele());
        assertEquals(FarmerIdentifierStatus.TRANSFERRED, oldId.getStatus());
        assertFalse(oldId.getIsCurrent());
        assertEquals(TransferStatus.APPROVED, response.status());
        assertEquals("FARMER-KB02-ET-0001", response.newFarmerCode());
        verify(notificationRepository).save(any(Notification.class));
    }
}
