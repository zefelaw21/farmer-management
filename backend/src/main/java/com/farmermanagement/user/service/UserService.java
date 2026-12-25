package com.farmermanagement.user.service;

import com.farmermanagement.user.dto.UserDtos.CreateUserRequest;
import com.farmermanagement.user.dto.UserDtos.UpdateUserRequest;
import com.farmermanagement.user.dto.UserDtos.UserResponse;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.entity.UserRole;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.auth.repository.RoleRepository;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final KebeleRepository kebeleRepository;
    private final DaAssignmentRepository daAssignmentRepository;
    private final BankOfficerProfileRepository bankOfficerProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final SecurityUtils securityUtils;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (request.roles().size() != 1) {
            throw new BusinessRuleException("Only one role can be assigned per user");
        }
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username already exists: " + username);
        }
        String phone = blankToNull(request.phoneNumber());
        if (phone != null && userRepository.existsByPhoneNumber(phone)) {
            throw new ConflictException("Phone number already exists: " + phone);
        }

        User user = userRepository.save(User.builder()
                .fullName(request.fullName().trim())
                .username(username)
                .password(passwordEncoder.encode(request.password()))
                .phoneNumber(phone)
                .email(blankToNull(request.email()))
                .profilePhoto(blankToNull(request.profilePhoto()))
                .isActive(true)
                .build());

        for (RoleName roleName : request.roles()) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
            userRoleRepository.save(UserRole.builder().user(user).role(role).build());
        }

        auditService.log("CREATE", "users", user.getId(), null, Map.of("username", user.getUsername()));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateStatus(UUID id, boolean isActive) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        if (hasSuperAdminRole(id)) {
            throw new BusinessRuleException("Super Admin status cannot be changed");
        }
        boolean oldStatus = Boolean.TRUE.equals(user.getIsActive());
        user.setIsActive(isActive);
        User saved = userRepository.save(user);
        auditService.log("UPDATE_STATUS", "users", saved.getId(),
                Map.of("isActive", oldStatus), Map.of("isActive", isActive));
        return toResponse(saved);
    }

    @Transactional
    public UserResponse resetPassword(UUID id, String adminPassword, String newPassword) {
        verifySuperAdminPassword(adminPassword);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        if (hasSuperAdminRole(id)) {
            throw new BusinessRuleException("Super Admin password cannot be reset from User Management; use Account & Security");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        User saved = userRepository.save(user);
        auditService.log("RESET_PASSWORD", "users", saved.getId(), null, Map.of("username", saved.getUsername()));
        return toResponse(saved);
    }

    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        if (request.roles().size() != 1) {
            throw new BusinessRuleException("Only one role can be assigned per user");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        if (hasSuperAdminRole(id)) {
            throw new BusinessRuleException("Super Admin profile cannot be edited from User Management; use Account & Security");
        }

        String phone = request.phoneNumber() != null && !request.phoneNumber().isBlank()
                ? request.phoneNumber().trim()
                : null;
        if (phone != null) {
            userRepository.findByPhoneNumber(phone)
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> {
                        throw new ConflictException("Phone number already exists: " + phone);
                    });
        }

        user.setFullName(request.fullName().trim());
        user.setPhoneNumber(phone);
        user.setEmail(blankToNull(request.email()));
        if (request.profilePhoto() != null) {
            user.setProfilePhoto(blankToNull(request.profilePhoto()));
        }

        boolean passwordChanged = request.newPassword() != null && !request.newPassword().isBlank();
        if (passwordChanged) {
            verifySuperAdminPassword(request.adminPassword());
            user.setPassword(passwordEncoder.encode(request.newPassword()));
        }

        User saved = userRepository.save(user);

        List<UserRole> existingRoles = userRoleRepository.findByUserId(id);
        RoleName nextRole = request.roles().iterator().next();
        boolean wasDa = existingRoles.stream().anyMatch(ur -> ur.getRole().getName() == RoleName.DA);
        boolean wasBankOfficer = existingRoles.stream().anyMatch(ur ->
                ur.getRole().getName() == RoleName.BANK_SUPER_OFFICER || ur.getRole().getName() == RoleName.BANK_SUB_OFFICER);

        if (wasDa && nextRole != RoleName.DA) {
            kebeleRepository.findByCurrentDaUserId(id).ifPresent(k -> {
                k.setCurrentDaUser(null);
                kebeleRepository.save(k);
            });
            daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(id).ifPresent(a -> {
                a.setIsCurrent(false);
                a.setEndDate(java.time.LocalDate.now());
                daAssignmentRepository.save(a);
            });
        }
        if (wasBankOfficer && nextRole != RoleName.BANK_SUPER_OFFICER && nextRole != RoleName.BANK_SUB_OFFICER) {
            bankOfficerProfileRepository.findByUserIdAndIsActiveTrue(id).ifPresent(profile -> {
                profile.setIsActive(false);
                bankOfficerProfileRepository.save(profile);
            });
        }

        if (!existingRoles.isEmpty()) {
            userRoleRepository.deleteAll(existingRoles);
            userRoleRepository.flush();
        }
        for (RoleName roleName : request.roles()) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
            userRoleRepository.save(UserRole.builder().user(saved).role(role).build());
        }

        auditService.log("UPDATE", "users", saved.getId(), null,
                Map.of("username", saved.getUsername(), "passwordReset", passwordChanged));
        return toResponse(saved);
    }

    private void verifySuperAdminPassword(String adminPassword) {
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new BusinessRuleException("Super Admin password is required to reset a user's password");
        }
        User currentAdmin = securityUtils.currentUser();
        if (!passwordEncoder.matches(adminPassword, currentAdmin.getPassword())) {
            throw new BusinessRuleException("Super Admin password is incorrect");
        }
    }

    private boolean hasSuperAdminRole(UUID userId) {
        return userRoleRepository.findByUserId(userId).stream()
                .map(ur -> ur.getRole().getName())
                .anyMatch(role -> role == RoleName.SUPER_ADMIN);
    }

    private String blankToNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    private UserResponse toResponse(User user) {
        Set<RoleName> roles = userRoleRepository.findByUserId(user.getId()).stream()
                .map(ur -> ur.getRole().getName())
                .collect(Collectors.toSet());
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getProfilePhoto(),
                user.getIsActive(),
                roles,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
