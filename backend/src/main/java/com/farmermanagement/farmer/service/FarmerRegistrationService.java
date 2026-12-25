package com.farmermanagement.farmer.service;

import com.farmermanagement.farmer.dto.FarmerDtos.CreateFarmerRequest;
import com.farmermanagement.farmer.dto.FarmerDtos.FarmerResponse;
import com.farmermanagement.farmer.dto.FarmerDtos.UpdateFarmerRequest;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.common.util.FarmerCodeUtil;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerContact;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.entity.Gender;
import com.farmermanagement.farmer.entity.MaritalStatus;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class FarmerRegistrationService {

    private final FarmerRepository farmerRepository;
    private final FarmerIdentifierRepository identifierRepository;
    private final FarmerContactRepository contactRepository;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public FarmerResponse register(CreateFarmerRequest req) {
        scopeService.assertCanManageKebele(req.currentKebeleId());
        Kebele kebele = scopeService.requireKebele(req.currentKebeleId());

        Farmer farmer = farmerRepository.save(Farmer.builder()
                .firstName(req.firstName())
                .middleName(req.middleName())
                .lastName(req.lastName())
                .gender(req.gender())
                .dateOfBirth(req.dateOfBirth())
                .maritalStatus(req.maritalStatus())
                .educationLevel(req.educationLevel())
                .occupation(req.occupation())
                .primaryPhone(req.primaryPhone())
                .registrationDate(req.registrationDate() != null ? req.registrationDate() : LocalDate.now())
                .registeredBy(securityUtils.currentUser())
                .currentKebele(kebele)
                .profilePhoto(req.profilePhoto())
                .idCardPhoto(req.idCardPhoto())
                .status(FarmerStatus.ACTIVE)
                .build());

        FarmerIdentifier identifier = issueIdentifier(farmer, kebele);
        if (req.primaryPhone() != null && !req.primaryPhone().isBlank()) {
            contactRepository.save(FarmerContact.builder()
                    .farmer(farmer)
                    .phoneNumber(req.primaryPhone())
                    .contactOwnerName(formatFullName(farmer))
                    .relationship("SELF")
                    .isPrimary(true)
                    .build());
        }

        auditService.log("CREATE", "farmers", farmer.getId(), null,
                Map.of("farmerCode", identifier.getFarmerCode()));
        return toResponse(farmer, identifier.getFarmerCode());
    }

    @Transactional
    public FarmerIdentifier issueIdentifier(Farmer farmer, Kebele kebele) {
        Long maxSeq = identifierRepository.findMaxSequenceNumberByKebeleId(kebele.getId());
        long nextSeq = (maxSeq == null ? 0L : maxSeq) + 1L;
        String code = FarmerCodeUtil.formatFarmerCode(kebele.getKebeleCode(), nextSeq);
        return identifierRepository.save(FarmerIdentifier.builder()
                .farmer(farmer)
                .kebele(kebele)
                .sequenceNumber(nextSeq)
                .farmerCode(code)
                .status(FarmerIdentifierStatus.ACTIVE)
                .issuedAt(LocalDateTime.now())
                .isCurrent(true)
                .build());
    }

    @Transactional(readOnly = true)
    public List<FarmerResponse> list(UUID kebeleId) {
        if (securityUtils.hasRole(RoleName.DA) && !securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            UUID assigned = scopeService.requireAssignedKebeleForCurrentDa();
            return farmerRepository.findByCurrentKebeleIdAndStatus(assigned, FarmerStatus.ACTIVE)
                    .stream().map(this::toResponse).toList();
        }
        List<Farmer> rows = kebeleId != null
                ? farmerRepository.findByCurrentKebeleIdAndStatus(kebeleId, FarmerStatus.ACTIVE)
                : farmerRepository.findByStatus(FarmerStatus.ACTIVE);
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FarmerResponse get(UUID id) {
        Farmer farmer = requireActiveFarmer(id);
        if (securityUtils.hasRole(RoleName.DA) && !securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            scopeService.assertCanManageFarmer(farmer);
        }
        return toResponse(farmer);
    }

    @Transactional
    public FarmerResponse update(UUID id, UpdateFarmerRequest req) {
        Farmer farmer = requireActiveFarmer(id);
        scopeService.assertCanManageFarmer(farmer);
        farmer.setFirstName(req.firstName());
        farmer.setMiddleName(req.middleName());
        farmer.setLastName(req.lastName());
        farmer.setGender(req.gender());
        farmer.setDateOfBirth(req.dateOfBirth());
        farmer.setMaritalStatus(req.maritalStatus());
        farmer.setEducationLevel(req.educationLevel());
        farmer.setOccupation(req.occupation());
        farmer.setPrimaryPhone(req.primaryPhone());
        farmer.setProfilePhoto(req.profilePhoto());
        farmer.setIdCardPhoto(req.idCardPhoto());
        Farmer saved = farmerRepository.save(farmer);
        syncPrimaryContact(saved, req.primaryPhone());
        auditService.log("UPDATE", "farmers", saved.getId(), null, Map.of("updated", true));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FarmerResponse> listDeleted() {
        return farmerRepository.findByStatus(FarmerStatus.DELETED).stream()
                .map(this::toResponse)
                .toList();
    }

    private void syncPrimaryContact(Farmer farmer, String phone) {
        var contacts = contactRepository.findByFarmerId(farmer.getId());
        var primary = contacts.stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsRemoved()) && Boolean.TRUE.equals(c.getIsPrimary()))
                .findFirst()
                .orElse(null);
        if (primary == null) {
            return;
        }
        if (phone == null || phone.isBlank()) {
            primary.setIsPrimary(false);
            contactRepository.save(primary);
            return;
        }
        primary.setPhoneNumber(phone.trim());
        contactRepository.save(primary);
    }

    public Farmer requireActiveFarmer(UUID id) {
        Farmer farmer = farmerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found: " + id));
        if (farmer.getStatus() == FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted: " + id);
        }
        return farmer;
    }

    public FarmerResponse toResponse(Farmer farmer) {
        String code = identifierRepository.findByFarmerIdAndIsCurrentTrue(farmer.getId())
                .map(FarmerIdentifier::getFarmerCode)
                .orElse(null);
        return toResponse(farmer, code);
    }

    public FarmerResponse toResponse(Farmer f, String code) {
        return new FarmerResponse(
                f.getId(), code, f.getFirstName(), f.getMiddleName(), f.getLastName(),
                f.getGender(), f.getDateOfBirth(), f.getMaritalStatus(), f.getEducationLevel(),
                f.getOccupation(), f.getPrimaryPhone(), f.getRegistrationDate(),
                f.getCurrentKebele().getId(), f.getCurrentKebele().getName(),
                f.getCurrentKebele().getKebeleCode(), f.getProfilePhoto(), f.getIdCardPhoto(),
                f.getStatus(), f.getDeletedAt(), f.getCreatedAt(), f.getUpdatedAt()
        );
    }

    public String formatFullName(Farmer f) {
        return String.join(" ",
                Stream.of(f.getFirstName(), f.getMiddleName(), f.getLastName())
                        .filter(s -> s != null && !s.isBlank())
                        .toList());
    }
}
