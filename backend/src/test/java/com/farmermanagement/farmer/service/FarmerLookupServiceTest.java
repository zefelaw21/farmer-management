package com.farmermanagement.farmer.service;

import com.farmermanagement.common.util.FarmerCodeUtil;
import com.farmermanagement.farmer.dto.FarmerDtos.BankFarmerLookupResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerReadOnlyViewResponse;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.location.entity.Kebele;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmerLookupServiceTest {

    @Mock
    private FarmerRepository farmerRepository;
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

    @Test
    void searchReadOnlyViewsMatchesByNamePhoneAndId() {
        UUID farmerId = UUID.randomUUID();
        Kebele kebele = Kebele.builder().id(UUID.randomUUID()).name("Bole").kebeleCode("KB01").build();
        Farmer farmer = Farmer.builder()
                .id(farmerId)
                .firstName("Abebe")
                .lastName("Bikila")
                .primaryPhone("0911223344")
                .status(FarmerStatus.ACTIVE)
                .currentKebele(kebele)
                .build();
        FarmerIdentifier activeId = FarmerIdentifier.builder()
                .id(UUID.randomUUID())
                .farmer(farmer)
                .farmerCode("FARMER-KB01-ET-0001")
                .status(FarmerIdentifierStatus.ACTIVE)
                .isCurrent(true)
                .build();

        when(identifierRepository.findByFarmerCode("abebe")).thenReturn(Optional.empty());
        when(identifierRepository.findByFarmerCode("ABEBE")).thenReturn(Optional.empty());
        when(farmerRepository.findByStatus(FarmerStatus.ACTIVE)).thenReturn(List.of(farmer));
        when(identifierRepository.findByFarmerIdAndIsCurrentTrue(farmerId)).thenReturn(Optional.of(activeId));
        when(contactRepository.findByFarmerId(farmerId)).thenReturn(List.of());
        when(houseRepository.findByFarmerId(farmerId)).thenReturn(List.of());

        List<FarmerReadOnlyViewResponse> byName = lookupService.searchReadOnlyViews("abebe");
        assertEquals(1, byName.size());
        assertEquals("FARMER-KB01-ET-0001", byName.get(0).farmerCode());
        assertEquals("Abebe Bikila", byName.get(0).fullName());

        when(identifierRepository.findByFarmerCode("091122")).thenReturn(Optional.empty());
        List<FarmerReadOnlyViewResponse> byPhone = lookupService.searchReadOnlyViews("091122");
        assertEquals(1, byPhone.size());

        when(identifierRepository.findByFarmerCode(farmerId.toString())).thenReturn(Optional.empty());
        when(identifierRepository.findByFarmerCode(farmerId.toString().toUpperCase())).thenReturn(Optional.empty());
        when(farmerRepository.findById(farmerId)).thenReturn(Optional.of(farmer));
        List<FarmerReadOnlyViewResponse> byId = lookupService.searchReadOnlyViews(farmerId.toString());
        assertEquals(1, byId.size());
        assertEquals("Abebe Bikila", byId.get(0).fullName());
    }
}
