package com.farmermanagement.transfer.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.transfer.dto.TransferDtos.TransferResponse;
import com.farmermanagement.transfer.entity.FarmerTransfer;
import com.farmermanagement.transfer.entity.TransferStatus;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceScopeTest {

    @Mock private FarmerTransferRepository transferRepository;
    @Mock private FarmerRepository farmerRepository;
    @Mock private FarmerIdentifierRepository identifierRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private FarmerRegistrationService farmerService;
    @Mock private AccessScopeService scopeService;
    @Mock private SecurityUtils securityUtils;
    @Mock private AuditService auditService;

    @InjectMocks
    private TransferService transferService;

    @Test
    void listByFarmerChecksViewPermission() {
        UUID farmerId = UUID.randomUUID();
        Kebele k1 = Kebele.builder().id(UUID.randomUUID()).build();
        Kebele k2 = Kebele.builder().id(UUID.randomUUID()).build();
        Farmer farmer = Farmer.builder().id(farmerId).currentKebele(k1).build();
        FarmerTransfer transfer = FarmerTransfer.builder()
                .id(UUID.randomUUID())
                .farmer(farmer)
                .oldKebele(k1)
                .newKebele(k2)
                .status(TransferStatus.PENDING)
                .requestDate(LocalDateTime.now())
                .build();

        when(farmerService.requireActiveFarmer(farmerId)).thenReturn(farmer);
        when(transferRepository.findByFarmerIdOrderByRequestDateDesc(farmerId)).thenReturn(List.of(transfer));

        List<TransferResponse> result = transferService.listByFarmer(farmerId);

        verify(scopeService).assertCanViewFarmer(farmer);
        assertEquals(1, result.size());
    }

    @Test
    void listForCurrentScopeReturnsIncomingAndOutgoingForDa() {
        UUID myKebeleId = UUID.randomUUID();
        UUID otherKebeleId1 = UUID.randomUUID();
        UUID otherKebeleId2 = UUID.randomUUID();
        Kebele myKebele = Kebele.builder().id(myKebeleId).build();
        Kebele kOther1 = Kebele.builder().id(otherKebeleId1).build();
        Kebele kOther2 = Kebele.builder().id(otherKebeleId2).build();
        Farmer farmer = Farmer.builder().id(UUID.randomUUID()).build();

        FarmerTransfer incoming = FarmerTransfer.builder()
                .id(UUID.randomUUID()).farmer(farmer).oldKebele(kOther1).newKebele(myKebele)
                .status(TransferStatus.PENDING).requestDate(LocalDateTime.now()).build();
        FarmerTransfer outgoing = FarmerTransfer.builder()
                .id(UUID.randomUUID()).farmer(farmer).oldKebele(myKebele).newKebele(kOther2)
                .status(TransferStatus.APPROVED).requestDate(LocalDateTime.now().minusDays(1)).build();
        FarmerTransfer unrelated = FarmerTransfer.builder()
                .id(UUID.randomUUID()).farmer(farmer).oldKebele(kOther1).newKebele(kOther2)
                .status(TransferStatus.PENDING).requestDate(LocalDateTime.now()).build();

        when(securityUtils.hasRole(RoleName.SUPER_ADMIN)).thenReturn(false);
        when(scopeService.requireAssignedKebeleForCurrentDa()).thenReturn(myKebeleId);
        when(transferRepository.findAll()).thenReturn(List.of(incoming, outgoing, unrelated));

        List<TransferResponse> result = transferService.listForCurrentScope();

        assertEquals(2, result.size());
        assertEquals(incoming.getId(), result.get(0).id());
        assertEquals(outgoing.getId(), result.get(1).id());
    }
}
