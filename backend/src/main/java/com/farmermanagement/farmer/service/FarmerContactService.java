package com.farmermanagement.farmer.service;

import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerContactRequest;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerContactResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerContact;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.security.AccessScopeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FarmerContactService {

    private final FarmerRepository farmerRepository;
    private final FarmerContactRepository contactRepository;
    private final FarmerRegistrationService registrationService;
    private final FarmerLookupService lookupService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;

    @Transactional
    public FarmerContactResponse add(UUID farmerId, FarmerContactRequest req) {
        Farmer farmer = registrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        boolean primary = Boolean.TRUE.equals(req.isPrimary());
        if (primary) {
            contactRepository.findByFarmerId(farmerId).stream()
                    .filter(c -> Boolean.TRUE.equals(c.getIsPrimary()))
                    .forEach(c -> {
                        c.setIsPrimary(false);
                        contactRepository.save(c);
                    });
            farmer.setPrimaryPhone(req.phoneNumber());
            farmerRepository.save(farmer);
        }
        FarmerContact saved = contactRepository.save(FarmerContact.builder()
                .farmer(farmer)
                .phoneNumber(req.phoneNumber())
                .contactOwnerName(req.contactOwnerName())
                .relationship(req.relationship())
                .isPrimary(primary)
                .build());
        return lookupService.toContactResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FarmerContactResponse> list(UUID farmerId) {
        Farmer farmer = registrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return contactRepository.findByFarmerId(farmerId).stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()))
                .map(lookupService::toContactResponse)
                .toList();
    }

    @Transactional
    public FarmerContactResponse update(UUID contactId, FarmerContactRequest req) {
        FarmerContact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found: " + contactId));
        Farmer farmer = contact.getFarmer();
        scopeService.assertCanManageFarmer(farmer);

        String oldSummary = contact.getPhoneNumber() + " (" + (contact.getContactOwnerName() != null ? contact.getContactOwnerName() : "—") + ")";
        boolean primary = Boolean.TRUE.equals(req.isPrimary());
        if (primary) {
            contactRepository.findByFarmerId(farmer.getId()).stream()
                    .filter(c -> !c.getId().equals(contactId) && Boolean.TRUE.equals(c.getIsPrimary()) && !Boolean.TRUE.equals(c.getIsRemoved()))
                    .forEach(c -> {
                        c.setIsPrimary(false);
                        contactRepository.save(c);
                    });
            farmer.setPrimaryPhone(req.phoneNumber());
            farmerRepository.save(farmer);
        }
        contact.setPhoneNumber(req.phoneNumber());
        contact.setContactOwnerName(req.contactOwnerName());
        contact.setRelationship(req.relationship());
        contact.setIsPrimary(primary);
        FarmerContact saved = contactRepository.save(contact);

        String newSummary = saved.getPhoneNumber() + " (" + (saved.getContactOwnerName() != null ? saved.getContactOwnerName() : "—") + ")";
        historyService.record(farmer, "CONTACT", saved.getId(), saved.getPhoneNumber(),
                "UPDATED", "Contact details updated", null, oldSummary, newSummary);
        return lookupService.toContactResponse(saved);
    }

    @Transactional
    public void remove(UUID contactId, RemoveWithReasonRequest req) {
        FarmerContact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found: " + contactId));
        Farmer farmer = contact.getFarmer();
        scopeService.assertCanManageFarmer(farmer);
        String eventType = req.eventType() != null && !req.eventType().isBlank() ? req.eventType().trim().toUpperCase() : "REMOVED";
        String oldSummary = contact.getPhoneNumber() + " (" + (contact.getContactOwnerName() != null ? contact.getContactOwnerName() : "—") + ")";

        contact.setIsRemoved(true);
        contact.setIsPrimary(false);
        contact.setRemovalReason(req.reason());
        contact.setRemovedAt(LocalDateTime.now());
        contactRepository.save(contact);

        historyService.record(farmer, "CONTACT", contact.getId(), contact.getPhoneNumber(),
                eventType, req.reason(), req.eventDate(), oldSummary, "Removed from active contacts");
    }
}
