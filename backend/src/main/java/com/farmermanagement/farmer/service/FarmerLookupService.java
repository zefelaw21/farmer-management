package com.farmermanagement.farmer.service;

import com.farmermanagement.farmer.dto.FarmerDtos.BankFarmerLookupResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerContactResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerHouseResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerReadOnlyViewResponse;

import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerContact;
import com.farmermanagement.farmer.entity.FarmerHouse;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FarmerLookupService {

    private final FarmerIdentifierRepository identifierRepository;
    private final FarmerContactRepository contactRepository;
    private final FarmerHouseRepository houseRepository;
    private final FarmerRegistrationService registrationService;

    @Transactional(readOnly = true)
    public BankFarmerLookupResponse lookupByCode(String farmerCode) {
        FarmerIdentifier idRecord = identifierRepository.findByFarmerCode(farmerCode)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer identifier not found: " + farmerCode));

        if (idRecord.getStatus() == FarmerIdentifierStatus.TRANSFERRED
                || !Boolean.TRUE.equals(idRecord.getIsCurrent())) {
            return new BankFarmerLookupResponse(
                    true,
                    farmerCode,
                    FarmerIdentifierStatus.TRANSFERRED,
                    "Farmer has transferred. New identifier and profile cannot be revealed via old code.",
                    null
            );
        }

        Farmer farmer = idRecord.getFarmer();
        if (farmer.getStatus() == FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer record is deleted");
        }
        return new BankFarmerLookupResponse(
                false,
                farmerCode,
                idRecord.getStatus(),
                "Active farmer identifier",
                registrationService.toResponse(farmer, idRecord.getFarmerCode())
        );
    }

    @Transactional(readOnly = true)
    public FarmerReadOnlyViewResponse readOnlyView(String farmerCode) {
        FarmerIdentifier idRecord = identifierRepository.findByFarmerCode(farmerCode)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer identifier not found: " + farmerCode));
        if (idRecord.getStatus() == FarmerIdentifierStatus.TRANSFERRED
                || !Boolean.TRUE.equals(idRecord.getIsCurrent())) {
            throw new BusinessRuleException("Identifier is no longer active because the farmer transferred");
        }
        Farmer farmer = idRecord.getFarmer();
        if (farmer.getStatus() == FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer not found");
        }
        return new FarmerReadOnlyViewResponse(
                idRecord.getFarmerCode(),
                registrationService.formatFullName(farmer),
                farmer.getGender(),
                farmer.getDateOfBirth(),
                farmer.getPrimaryPhone(),
                farmer.getCurrentKebele().getName(),
                farmer.getCurrentKebele().getKebeleCode(),
                farmer.getProfilePhoto(),
                farmer.getIdCardPhoto(),
                farmer.getStatus(),
                contactRepository.findByFarmerId(farmer.getId()).stream()
                        .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                        .map(this::toContactResponse)
                        .toList(),
                houseRepository.findByFarmerId(farmer.getId()).stream()
                        .filter(h -> !Boolean.TRUE.equals(h.getIsRemoved()))
                        .map(this::toHouseResponse)
                        .toList()
        );
    }

    public FarmerContactResponse toContactResponse(FarmerContact c) {
        return new FarmerContactResponse(c.getId(), c.getFarmer().getId(), c.getPhoneNumber(),
                c.getContactOwnerName(), c.getRelationship(), c.getIsPrimary());
    }

    public FarmerHouseResponse toHouseResponse(FarmerHouse h) {
        return new FarmerHouseResponse(h.getId(), h.getFarmer().getId(), h.getHouseType(),
                h.getOwnershipStatus(), h.getDescription(), h.getEstimatedValue(), h.getPhotoUrl());
    }
}
