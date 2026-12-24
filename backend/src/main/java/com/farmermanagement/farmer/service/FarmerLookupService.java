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
import com.farmermanagement.farmer.repository.FarmerRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FarmerLookupService {

    private final FarmerRepository farmerRepository;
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
        List<FarmerContact> activeContacts = activeContactsForFarmer(farmer.getId());
        return toReadOnlyView(farmer, idRecord.getFarmerCode(), activeContacts);
    }

    @Transactional(readOnly = true)
    public List<FarmerReadOnlyViewResponse> searchReadOnlyViews(String query) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.isEmpty()) {
            return List.of();
        }

        // Exact identifier lookup preserves the transferred-code privacy rule.
        Optional<FarmerIdentifier> exactCode = identifierRepository.findByFarmerCode(trimmed);
        if (exactCode.isEmpty() && !trimmed.equals(trimmed.toUpperCase(Locale.ROOT))) {
            exactCode = identifierRepository.findByFarmerCode(trimmed.toUpperCase(Locale.ROOT));
        }
        if (exactCode.isPresent()) {
            FarmerIdentifier idRecord = exactCode.get();
            if (idRecord.getStatus() == FarmerIdentifierStatus.TRANSFERRED
                    || !Boolean.TRUE.equals(idRecord.getIsCurrent())) {
                throw new BusinessRuleException("Identifier is no longer active because the farmer transferred");
            }
            Farmer farmer = idRecord.getFarmer();
            if (farmer.getStatus() == FarmerStatus.DELETED) {
                throw new ResourceNotFoundException("Farmer not found");
            }
            return List.of(toReadOnlyView(farmer, idRecord.getFarmerCode(), activeContactsForFarmer(farmer.getId())));
        }

        // Direct UUID lookup if the user pasted a farmer ID.
        try {
            UUID id = UUID.fromString(trimmed);
            Optional<Farmer> byId = farmerRepository.findById(id)
                    .filter(f -> f.getStatus() == FarmerStatus.ACTIVE);
            if (byId.isPresent()) {
                Farmer farmer = byId.get();
                String code = currentActiveCode(farmer.getId());
                return List.of(toReadOnlyView(farmer, code, activeContactsForFarmer(farmer.getId())));
            }
        } catch (IllegalArgumentException ignored) {
            // Not a UUID — continue with name, phone, partial code, and ID search.
        }

        String q = trimmed.toLowerCase(Locale.ROOT);
        if (q.length() < 3) {
            throw new BusinessRuleException("Enter at least 3 characters to search by name or phone");
        }
        List<FarmerReadOnlyViewResponse> results = new ArrayList<>();
        for (Farmer farmer : farmerRepository.findByStatus(FarmerStatus.ACTIVE)) {
            String fullName = formatName(farmer);
            String code = currentActiveCode(farmer.getId());
            List<FarmerContact> contacts = activeContactsForFarmer(farmer.getId());

            boolean matchesBasic = Stream.of(
                    fullName,
                    farmer.getFirstName(),
                    farmer.getMiddleName(),
                    farmer.getLastName(),
                    farmer.getPrimaryPhone(),
                    code,
                    farmer.getId() != null ? farmer.getId().toString() : null
            ).anyMatch(val -> val != null && val.toLowerCase(Locale.ROOT).contains(q));

            boolean matchesContact = contacts.stream().anyMatch(c ->
                    (c.getPhoneNumber() != null && c.getPhoneNumber().toLowerCase(Locale.ROOT).contains(q))
                    || (c.getContactOwnerName() != null && c.getContactOwnerName().toLowerCase(Locale.ROOT).contains(q))
            );

            if (matchesBasic || matchesContact) {
                results.add(toReadOnlyView(farmer, code, contacts));
                if (results.size() >= 10) {
                    break;
                }
            }
        }
        return results;
    }

    private List<FarmerContact> activeContactsForFarmer(UUID farmerId) {
        return contactRepository.findByFarmerId(farmerId).stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                .toList();
    }

    private String currentActiveCode(UUID farmerId) {
        return identifierRepository.findByFarmerIdAndIsCurrentTrue(farmerId)
                .filter(fi -> fi.getStatus() == FarmerIdentifierStatus.ACTIVE)
                .map(FarmerIdentifier::getFarmerCode)
                .orElse(null);
    }

    private String formatName(Farmer farmer) {
        String formatted = registrationService.formatFullName(farmer);
        if (formatted != null && !formatted.isBlank()) {
            return formatted;
        }
        return String.join(" ", Stream.of(farmer.getFirstName(), farmer.getMiddleName(), farmer.getLastName())
                .filter(s -> s != null && !s.isBlank())
                .toList());
    }

    private FarmerReadOnlyViewResponse toReadOnlyView(Farmer farmer, String farmerCode, List<FarmerContact> activeContacts) {
        return new FarmerReadOnlyViewResponse(
                farmerCode,
                formatName(farmer),
                farmer.getGender(),
                farmer.getDateOfBirth(),
                farmer.getPrimaryPhone(),
                farmer.getCurrentKebele() != null ? farmer.getCurrentKebele().getName() : null,
                farmer.getCurrentKebele() != null ? farmer.getCurrentKebele().getKebeleCode() : null,
                farmer.getProfilePhoto(),
                farmer.getIdCardPhoto(),
                farmer.getStatus(),
                activeContacts.stream()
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
