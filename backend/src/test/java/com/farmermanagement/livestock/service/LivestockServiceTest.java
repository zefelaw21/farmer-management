package com.farmermanagement.livestock.service;

import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.livestock.dto.LivestockDtos.LivestockEventRequest;
import com.farmermanagement.livestock.entity.Livestock;
import com.farmermanagement.livestock.entity.LivestockEvent;
import com.farmermanagement.livestock.repository.LivestockEventRepository;
import com.farmermanagement.livestock.repository.LivestockProductRepository;
import com.farmermanagement.livestock.repository.LivestockRepository;
import com.farmermanagement.livestock.repository.LivestockTypeRepository;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LivestockServiceTest {

    @Mock
    private LivestockTypeRepository typeRepository;
    @Mock
    private LivestockRepository livestockRepository;
    @Mock
    private LivestockEventRepository eventRepository;
    @Mock
    private LivestockProductRepository productRepository;
    @Mock
    private CollateralAssetRepository collateralRepository;
    @Mock
    private FarmerRegistrationService farmerService;
    @Mock
    private FarmerHistoryService historyService;
    @Mock
    private AccessScopeService scopeService;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private LivestockService livestockService;

    @Test
    void birthEventIncreasesQuantityAndRecalculatesTotalValue() {
        UUID livestockId = UUID.randomUUID();
        Farmer farmer = Farmer.builder()
                .id(UUID.randomUUID())
                .currentKebele(Kebele.builder().id(UUID.randomUUID()).build())
                .build();
        Livestock livestock = Livestock.builder()
                .id(livestockId)
                .farmer(farmer)
                .quantity(5L)
                .unitValue(new BigDecimal("10000.00"))
                .totalValue(new BigDecimal("50000.00"))
                .build();

        when(livestockRepository.findById(livestockId)).thenReturn(Optional.of(livestock));
        when(securityUtils.currentUser()).thenReturn(User.builder().id(UUID.randomUUID()).build());
        when(eventRepository.save(any(LivestockEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        livestockService.addEvent(livestockId,
                new LivestockEventRequest("BIRTH", 2L, LocalDate.now(), null, "Calves born"));

        assertEquals(7L, livestock.getQuantity());
        assertEquals(new BigDecimal("70000.00"), livestock.getTotalValue());
    }

    @Test
    void saleEventRejectsNegativeResultingQuantity() {
        UUID livestockId = UUID.randomUUID();
        Farmer farmer = Farmer.builder()
                .id(UUID.randomUUID())
                .currentKebele(Kebele.builder().id(UUID.randomUUID()).build())
                .build();
        Livestock livestock = Livestock.builder().id(livestockId).farmer(farmer).quantity(2L).build();

        when(livestockRepository.findById(livestockId)).thenReturn(Optional.of(livestock));

        assertThrows(BusinessRuleException.class, () -> livestockService.addEvent(
                livestockId, new LivestockEventRequest("SALE", 5L, LocalDate.now(), null, "Oversold")));
    }
}
