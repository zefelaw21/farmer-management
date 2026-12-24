package com.farmermanagement.location.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.location.dto.LocationDtos.*;
import com.farmermanagement.location.entity.DaAssignment;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.entity.Region;
import com.farmermanagement.location.entity.Woreda;
import com.farmermanagement.location.entity.Zone;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.location.repository.RegionRepository;
import com.farmermanagement.location.repository.WoredaRepository;
import com.farmermanagement.location.repository.ZoneRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocationService {

    private final RegionRepository regionRepository;
    private final ZoneRepository zoneRepository;
    private final WoredaRepository woredaRepository;
    private final KebeleRepository kebeleRepository;
    private final DaAssignmentRepository daAssignmentRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public RegionResponse createRegion(CreateRegionRequest request) {
        if (regionRepository.findByNameIgnoreCase(request.name()).isPresent()) {
            throw new ConflictException("Region already exists: " + request.name());
        }
        Region region = regionRepository.save(Region.builder().name(request.name()).build());
        return new RegionResponse(region.getId(), region.getName(), region.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<RegionResponse> listRegions() {
        return regionRepository.findAll().stream()
                .map(r -> new RegionResponse(r.getId(), r.getName(), r.getCreatedAt()))
                .toList();
    }

    @Transactional
    public ZoneResponse createZone(CreateZoneRequest request) {
        Region region = regionRepository.findById(request.regionId())
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + request.regionId()));
        Zone zone = zoneRepository.save(Zone.builder().name(request.name()).region(region).build());
        return new ZoneResponse(zone.getId(), zone.getName(), region.getId(), region.getName());
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> listZones(UUID regionId) {
        List<Zone> zones = regionId != null ? zoneRepository.findByRegionId(regionId) : zoneRepository.findAll();
        return zones.stream()
                .map(z -> new ZoneResponse(z.getId(), z.getName(), z.getRegion().getId(), z.getRegion().getName()))
                .toList();
    }

    @Transactional
    public WoredaResponse createWoreda(CreateWoredaRequest request) {
        Zone zone = zoneRepository.findById(request.zoneId())
                .orElseThrow(() -> new ResourceNotFoundException("Zone not found: " + request.zoneId()));
        Woreda woreda = woredaRepository.save(Woreda.builder().name(request.name()).zone(zone).build());
        return new WoredaResponse(woreda.getId(), woreda.getName(), zone.getId(), zone.getName());
    }

    @Transactional(readOnly = true)
    public List<WoredaResponse> listWoredas(UUID zoneId) {
        List<Woreda> woredas = zoneId != null ? woredaRepository.findByZoneId(zoneId) : woredaRepository.findAll();
        return woredas.stream()
                .map(w -> new WoredaResponse(w.getId(), w.getName(), w.getZone().getId(), w.getZone().getName()))
                .toList();
    }

    @Transactional
    public KebeleResponse createKebele(CreateKebeleRequest request) {
        if (kebeleRepository.findByKebeleCode(request.kebeleCode()).isPresent()) {
            throw new ConflictException("Kebele code already exists: " + request.kebeleCode());
        }
        Woreda woreda = woredaRepository.findById(request.woredaId())
                .orElseThrow(() -> new ResourceNotFoundException("Woreda not found: " + request.woredaId()));
        Kebele kebele = kebeleRepository.save(Kebele.builder()
                .name(request.name())
                .kebeleCode(request.kebeleCode())
                .woreda(woreda)
                .build());
        return toKebeleResponse(kebele);
    }

    @Transactional(readOnly = true)
    public List<KebeleResponse> listKebeles(UUID woredaId) {
        List<Kebele> kebeles = woredaId != null ? kebeleRepository.findByWoredaId(woredaId) : kebeleRepository.findAll();
        return kebeles.stream().map(this::toKebeleResponse).toList();
    }

    @Transactional
    public DaAssignmentResponse assignDa(AssignDaRequest request) {
        User daUser = userRepository.findById(request.daUserId())
                .orElseThrow(() -> new ResourceNotFoundException("DA user not found: " + request.daUserId()));
        boolean hasDaRole = userRoleRepository.findByUserId(daUser.getId()).stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.DA);
        if (!hasDaRole) {
            throw new BusinessRuleException("Assigned user must have the DA role");
        }

        Kebele kebele = kebeleRepository.findById(request.kebeleId())
                .orElseThrow(() -> new ResourceNotFoundException("Kebele not found: " + request.kebeleId()));

        LocalDate startDate = request.startDate() != null ? request.startDate() : LocalDate.now();

        daAssignmentRepository.findByKebeleIdAndIsCurrentTrue(kebele.getId()).ifPresent(existing -> {
            existing.setIsCurrent(false);
            existing.setEndDate(startDate);
            daAssignmentRepository.save(existing);
        });

        daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(daUser.getId()).ifPresent(existing -> {
            existing.setIsCurrent(false);
            existing.setEndDate(startDate);
            if (!existing.getKebele().getId().equals(kebele.getId())) {
                Kebele prevKebele = existing.getKebele();
                prevKebele.setCurrentDaUser(null);
                kebeleRepository.save(prevKebele);
            }
            daAssignmentRepository.save(existing);
        });

        User assignedBy = securityUtils.currentUser();
        DaAssignment assignment = daAssignmentRepository.save(DaAssignment.builder()
                .daUser(daUser)
                .kebele(kebele)
                .assignedBy(assignedBy)
                .startDate(startDate)
                .isCurrent(true)
                .build());

        kebele.setCurrentDaUser(daUser);
        kebeleRepository.save(kebele);

        auditService.log("ASSIGN_DA", "da_assignments", assignment.getId(), null,
                Map.of("daUserId", daUser.getId().toString(), "kebeleId", kebele.getId().toString()));

        return new DaAssignmentResponse(
                assignment.getId(),
                daUser.getId(),
                daUser.getFullName(),
                kebele.getId(),
                kebele.getKebeleCode(),
                assignedBy.getId(),
                assignment.getStartDate(),
                assignment.getEndDate(),
                assignment.getIsCurrent()
        );
    }

    @Transactional(readOnly = true)
    public List<DaAssignmentResponse> listDaAssignments(UUID kebeleId) {
        if (securityUtils.hasRole(RoleName.DA) && !securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            UUID userId = securityUtils.currentUserId();
            UUID assigned = daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(userId)
                    .map(a -> a.getKebele().getId())
                    .or(() -> kebeleRepository.findByCurrentDaUserId(userId).map(Kebele::getId))
                    .orElseThrow(() -> new ForbiddenOperationException("DA has no active Kebele assignment"));
            if (!assigned.equals(kebeleId)) {
                throw new ForbiddenOperationException("DA can view assignments only for the assigned Kebele");
            }
        }
        return daAssignmentRepository.findByKebeleIdOrderByStartDateDesc(kebeleId).stream()
                .map(a -> new DaAssignmentResponse(
                        a.getId(),
                        a.getDaUser().getId(),
                        a.getDaUser().getFullName(),
                        a.getKebele().getId(),
                        a.getKebele().getKebeleCode(),
                        a.getAssignedBy() != null ? a.getAssignedBy().getId() : null,
                        a.getStartDate(),
                        a.getEndDate(),
                        a.getIsCurrent()
                ))
                .toList();
    }

    private KebeleResponse toKebeleResponse(Kebele k) {
        return new KebeleResponse(
                k.getId(),
                k.getName(),
                k.getKebeleCode(),
                k.getWoreda().getId(),
                k.getWoreda().getName(),
                k.getCurrentDaUser() != null ? k.getCurrentDaUser().getId() : null,
                k.getCreatedAt()
        );
    }
}
