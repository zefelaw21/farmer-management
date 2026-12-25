package com.farmermanagement.family.service;

import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.family.dto.FamilyDtos.*;
import com.farmermanagement.family.entity.FamilyMember;
import com.farmermanagement.family.entity.FamilyMemberEvent;
import com.farmermanagement.family.repository.FamilyMemberEventRepository;
import com.farmermanagement.family.repository.FamilyMemberRepository;
import com.farmermanagement.farmer.dto.FarmerDtos.RemoveWithReasonRequest;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FamilyService {

    private static final Set<String> DEATH_EVENTS = Set.of("DEATH", "DIED", "DECEASED");

    private final FamilyMemberRepository memberRepository;
    private final FamilyMemberEventRepository eventRepository;
    private final FarmerRegistrationService farmerRegistrationService;
    private final FarmerHistoryService historyService;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;

    @Transactional
    public FamilyMemberResponse addMember(UUID farmerId, FamilyMemberRequest req) {
        Farmer farmer = farmerRegistrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanManageFarmer(farmer);
        FamilyMember saved = memberRepository.save(FamilyMember.builder()
                .farmer(farmer)
                .fullName(req.fullName())
                .gender(req.gender())
                .dateOfBirth(req.dateOfBirth())
                .relationship(req.relationship())
                .phoneNumber(req.phoneNumber())
                .isAlive(req.isAlive() != null ? req.isAlive() : true)
                .photoUrl(req.photoUrl())
                .build());
        return toMemberResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FamilyMemberResponse> listMembers(UUID farmerId) {
        Farmer farmer = farmerRegistrationService.requireActiveFarmer(farmerId);
        scopeService.assertCanViewFarmer(farmer);
        return memberRepository.findByFarmerId(farmerId).stream()
                .filter(m -> !Boolean.TRUE.equals(m.getIsRemoved()))
                .map(this::toMemberResponse)
                .toList();
    }

    @Transactional
    public FamilyMemberResponse updateMember(UUID memberId, FamilyMemberRequest req) {
        FamilyMember member = requireActiveMember(memberId);
        scopeService.assertCanManageFarmer(member.getFarmer());

        String oldSummary = member.getFullName() + " (" + (member.getRelationship() != null ? member.getRelationship() : "Member")
                + ", Alive: " + Boolean.TRUE.equals(member.getIsAlive()) + ")";
        member.setFullName(req.fullName());
        member.setGender(req.gender());
        member.setDateOfBirth(req.dateOfBirth());
        member.setRelationship(req.relationship());
        member.setPhoneNumber(req.phoneNumber());
        if (req.isAlive() != null) {
            member.setIsAlive(req.isAlive());
        }
        member.setPhotoUrl(req.photoUrl());
        FamilyMember saved = memberRepository.save(member);

        String newSummary = saved.getFullName() + " (" + (saved.getRelationship() != null ? saved.getRelationship() : "Member")
                + ", Alive: " + Boolean.TRUE.equals(saved.getIsAlive()) + ")";
        historyService.record(member.getFarmer(), "FAMILY", saved.getId(), saved.getFullName(),
                "UPDATED", "Family member updated", null, oldSummary, newSummary);
        return toMemberResponse(saved);
    }

    @Transactional
    public FamilyEventResponse addEvent(UUID memberId, FamilyEventRequest req) {
        FamilyMember member = requireActiveMember(memberId);
        scopeService.assertCanManageFarmer(member.getFarmer());

        String normalized = req.eventType().trim().toUpperCase(Locale.ROOT);
        String oldSummary = member.getFullName() + " (Alive: " + Boolean.TRUE.equals(member.getIsAlive()) + ")";
        if (DEATH_EVENTS.contains(normalized)) {
            member.setIsAlive(false);
        }
        if (Boolean.TRUE.equals(req.removeRecord())) {
            member.setIsRemoved(true);
            String reason = req.description() != null && !req.description().isBlank() ? req.description() : normalized;
            member.setRemovalReason(reason.length() > 500 ? reason.substring(0, 500) : reason);
            member.setRemovedAt(LocalDateTime.now());
        }
        memberRepository.save(member);

        FamilyMemberEvent saved = eventRepository.save(FamilyMemberEvent.builder()
                .familyMember(member)
                .eventType(req.eventType())
                .eventDate(req.eventDate())
                .description(req.description())
                .recordedBy(securityUtils.currentUser())
                .build());

        String newSummary = Boolean.TRUE.equals(member.getIsRemoved())
                ? "Removed from active list (" + normalized + ")"
                : member.getFullName() + " (Alive: " + Boolean.TRUE.equals(member.getIsAlive()) + ")";
        historyService.record(member.getFarmer(), "FAMILY", member.getId(),
                member.getFullName() + (member.getRelationship() != null ? " (" + member.getRelationship() + ")" : ""),
                normalized, req.description(), req.eventDate(), oldSummary, newSummary);
        return toEventResponse(saved);
    }

    @Transactional
    public void removeMember(UUID memberId, RemoveWithReasonRequest req) {
        FamilyMember member = requireActiveMember(memberId);
        scopeService.assertCanManageFarmer(member.getFarmer());

        String normalized = req.eventType() != null && !req.eventType().isBlank()
                ? req.eventType().trim().toUpperCase(Locale.ROOT)
                : "REMOVED";
        LocalDate eventDate = req.eventDate() != null ? req.eventDate() : LocalDate.now();
        String oldSummary = member.getFullName() + " (" + (member.getRelationship() != null ? member.getRelationship() : "Member") + ")";

        if (DEATH_EVENTS.contains(normalized)) {
            member.setIsAlive(false);
        }
        member.setIsRemoved(true);
        member.setRemovalReason(req.reason() != null && req.reason().length() > 500 ? req.reason().substring(0, 500) : req.reason());
        member.setRemovedAt(LocalDateTime.now());
        memberRepository.save(member);

        eventRepository.save(FamilyMemberEvent.builder()
                .familyMember(member)
                .eventType(normalized)
                .eventDate(eventDate)
                .description(req.reason())
                .recordedBy(securityUtils.currentUser())
                .build());

        historyService.record(member.getFarmer(), "FAMILY", member.getId(), oldSummary,
                normalized, req.reason(), eventDate, oldSummary, "Removed (" + normalized + ")");
    }

    @Transactional(readOnly = true)
    public List<FamilyEventResponse> listEvents(UUID memberId) {
        FamilyMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found: " + memberId));
        if (member.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new ResourceNotFoundException("Farmer is deleted");
        }
        scopeService.assertCanViewFarmer(member.getFarmer());
        return eventRepository.findByFamilyMemberId(memberId).stream().map(this::toEventResponse).toList();
    }

    private FamilyMember requireActiveMember(UUID memberId) {
        FamilyMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found: " + memberId));
        if (member.getFarmer().getStatus() == com.farmermanagement.farmer.entity.FarmerStatus.DELETED) {
            throw new BusinessRuleException("Cannot modify family member of a deleted farmer");
        }
        if (Boolean.TRUE.equals(member.getIsRemoved())) {
            throw new BusinessRuleException("Family member has already been removed");
        }
        return member;
    }

    private FamilyMemberResponse toMemberResponse(FamilyMember m) {
        return new FamilyMemberResponse(m.getId(), m.getFarmer().getId(), m.getFullName(), m.getGender(),
                m.getDateOfBirth(), m.getRelationship(), m.getPhoneNumber(), m.getIsAlive(),
                m.getPhotoUrl(), m.getCreatedAt());
    }

    private FamilyEventResponse toEventResponse(FamilyMemberEvent e) {
        return new FamilyEventResponse(e.getId(), e.getFamilyMember().getId(), e.getEventType(),
                e.getEventDate(), e.getDescription(), e.getRecordedBy() != null ? e.getRecordedBy().getId() : null);
    }
}
