package com.farmermanagement.farmer.service;

import com.farmermanagement.common.util.FarmerCodeUtil;
import com.farmermanagement.farmer.dto.FarmerDtos.BankFarmerLookupResponse;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.location.entity.Kebele;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmerLookupServiceTest {

    @Mock
    private FarmerIdentifierRepository identifierRepository;
    @Mock
    private FarmerContactRepository contactRepository;
    @Mock
    private FarmerHouseRepository houseRepository;
    @Mock
    private FarmerRegistrationService registrationService;

    @InjectMocks
    private FarmerLookupService lookupService;

    @Test
    void formatsFarmerCodeWithKebeleCodeAndSequence() {
        assertEquals("FARMER-KB01-ET-0007", FarmerCodeUtil.formatFarmerCode("KB01", 7L));
    }

    @Test
    void lookupByTransferredCodeHidesCurrentProfileAndNewIdentifier() {
        Farmer farmer = Farmer.builder()
                .id(UUID.randomUUID())
                .firstName("Abebe")
                .status(FarmerStatus.ACTIVE)
                .currentKebele(Kebele.builder().id(UUID.randomUUID()).name("New").kebeleCode("KB02").build())
                .build();

        FarmerIdentifier oldIdentifier = FarmerIdentifier.builder()
                .id(UUID.randomUUID())
                .farmer(farmer)
                .farmerCode("FARMER-KB01-ET-0001")
                .status(FarmerIdentifierStatus.TRANSFERRED)
                .isCurrent(false)
                .build();

        when(identifierRepository.findByFarmerCode("FARMER-KB01-ET-0001"))
                .thenReturn(Optional.of(oldIdentifier));

        BankFarmerLookupResponse response = lookupService.lookupByCode("FARMER-KB01-ET-0001");

        assertTrue(response.transferred());
        assertEquals(FarmerIdentifierStatus.TRANSFERRED, response.identifierStatus());
        assertNull(response.farmerProfile());
    }
}
