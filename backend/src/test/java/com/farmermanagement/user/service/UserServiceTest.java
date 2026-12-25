package com.farmermanagement.user.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.entity.UserRole;
import com.farmermanagement.auth.repository.RoleRepository;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.dto.UserDtos.CreateUserRequest;
import com.farmermanagement.user.dto.UserDtos.UpdateUserRequest;
import com.farmermanagement.user.dto.UserDtos.UserResponse;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private KebeleRepository kebeleRepository;
    @Mock
    private DaAssignmentRepository daAssignmentRepository;
    @Mock
    private BankOfficerProfileRepository bankOfficerProfileRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuditService auditService;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private UserService userService;

    @Test
    void resetPasswordVerifiesSuperAdminPasswordEncodesNewPasswordAndWritesAuditLog() {
        UUID userId = UUID.randomUUID();
        User admin = User.builder().id(UUID.randomUUID()).username("superadmin").password("admin-hash").build();
        User existing = User.builder()
                .id(userId)
                .fullName("Abebe")
                .username("DA")
                .password("old-hash")
                .isActive(true)
                .build();

        Role role = new Role();
        role.setName(RoleName.DA);

        when(securityUtils.currentUser()).thenReturn(admin);
        when(passwordEncoder.matches("Admin@123", "admin-hash")).thenReturn(true);
        when(userRepository.findById(userId)).thenReturn(Optional.of(existing));
        when(userRoleRepository.findByUserId(userId))
                .thenReturn(List.of(UserRole.builder().user(existing).role(role).build()));
        when(passwordEncoder.encode("NewSecret@123")).thenReturn("bcrypt-new-hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse resp = userService.resetPassword(userId, "Admin@123", "NewSecret@123");

        assertEquals("bcrypt-new-hash", existing.getPassword());
        assertEquals("DA", resp.username());
        verify(auditService).log(eq("RESET_PASSWORD"), eq("users"), eq(userId), eq(null),
                eq(Map.of("username", "DA")));
    }

    @Test
    void resetPasswordThrowsWhenSuperAdminPasswordIsWrong() {
        UUID userId = UUID.randomUUID();
        User admin = User.builder().id(UUID.randomUUID()).username("superadmin").password("admin-hash").build();
        when(securityUtils.currentUser()).thenReturn(admin);
        when(passwordEncoder.matches("WrongPass", "admin-hash")).thenReturn(false);

        assertThrows(BusinessRuleException.class,
                () -> userService.resetPassword(userId, "WrongPass", "NewSecret@123"));
    }

    @Test
    void updateUserUpdatesProfilePhotoRolesAndOptionalPasswordWithAdminVerification() {
        UUID userId = UUID.randomUUID();
        User admin = User.builder().id(UUID.randomUUID()).username("superadmin").password("admin-hash").build();
        User existing = User.builder()
                .id(userId)
                .fullName("Old Name")
                .username("da_test")
                .password("old-hash")
                .phoneNumber("+251911000111")
                .isActive(true)
                .build();

        Role newRole = new Role();
        newRole.setName(RoleName.BANK_SUB_OFFICER);

        when(securityUtils.currentUser()).thenReturn(admin);
        when(passwordEncoder.matches("Admin@123", "admin-hash")).thenReturn(true);
        when(userRepository.findById(userId)).thenReturn(Optional.of(existing));
        when(userRepository.findByPhoneNumber("+251922000222")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Secret@2026")).thenReturn("bcrypt-updated");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roleRepository.findByName(RoleName.BANK_SUB_OFFICER)).thenReturn(Optional.of(newRole));
        when(userRoleRepository.findByUserId(userId))
                .thenReturn(List.of())
                .thenReturn(List.of())
                .thenReturn(List.of(UserRole.builder().user(existing).role(newRole).build()));

        UserResponse resp = userService.updateUser(userId, new UpdateUserRequest(
                "New Name", "+251922000222", "new@agrifin.et", "/api/files/avatar.png",
                Set.of(RoleName.BANK_SUB_OFFICER), "Secret@2026", "Admin@123"
        ));

        assertEquals("New Name", existing.getFullName());
        assertEquals("+251922000222", existing.getPhoneNumber());
        assertEquals("/api/files/avatar.png", existing.getProfilePhoto());
        assertEquals("bcrypt-updated", existing.getPassword());
        assertEquals(Set.of(RoleName.BANK_SUB_OFFICER), resp.roles());
        verify(auditService).log(eq("UPDATE"), eq("users"), eq(userId), eq(null),
                eq(Map.of("username", "da_test", "passwordReset", true)));
    }

    @Test
    void updateUserRejectsMissingSuperAdminPasswordWhenResettingPassword() {
        UUID userId = UUID.randomUUID();
        User existing = User.builder().id(userId).username("u1").fullName("U1").password("h").isActive(true).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(existing));
        when(userRoleRepository.findByUserId(userId)).thenReturn(List.of());

        assertThrows(BusinessRuleException.class, () -> userService.updateUser(userId, new UpdateUserRequest(
                "U1", null, null, null, Set.of(RoleName.DA), "Secret@2026", ""
        )));
    }

    @Test
    void updateUserRejectsEditingSuperAdminAccount() {
        UUID adminId = UUID.randomUUID();
        User superAdmin = User.builder().id(adminId).username("superadmin").fullName("System Super Admin").password("h").isActive(true).build();
        Role saRole = new Role();
        saRole.setName(RoleName.SUPER_ADMIN);

        when(userRepository.findById(adminId)).thenReturn(Optional.of(superAdmin));
        when(userRoleRepository.findByUserId(adminId))
                .thenReturn(List.of(UserRole.builder().user(superAdmin).role(saRole).build()));

        assertThrows(BusinessRuleException.class, () -> userService.updateUser(adminId, new UpdateUserRequest(
                "Hacked Name", null, null, null, Set.of(RoleName.DA), null, null
        )));
        assertThrows(BusinessRuleException.class, () -> userService.updateStatus(adminId, false));
    }

    @Test
    void updateUserRejectsDuplicatePhoneOwnedByAnotherUser() {
        UUID userId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        User existing = User.builder().id(userId).username("u1").fullName("U1").password("h").isActive(true).build();
        User other = User.builder().id(otherId).username("u2").fullName("U2").password("h").phoneNumber("+251911111111").build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(existing));
        when(userRoleRepository.findByUserId(userId)).thenReturn(List.of());
        when(userRepository.findByPhoneNumber("+251911111111")).thenReturn(Optional.of(other));

        assertThrows(ConflictException.class, () -> userService.updateUser(userId, new UpdateUserRequest(
                "U1", "+251911111111", null, null, Set.of(RoleName.DA), null, null
        )));
    }

    @Test
    void createUserRejectsMultipleRoles() {
        CreateUserRequest req = new CreateUserRequest(
                "Multi Role", "multi", "Secret@123", null, null, null,
                Set.of(RoleName.DA, RoleName.FARMER)
        );

        assertThrows(BusinessRuleException.class, () -> userService.createUser(req));
    }

    @Test
    void resetPasswordThrowsWhenUserMissing() {
        UUID missingId = UUID.randomUUID();
        User admin = User.builder().id(UUID.randomUUID()).username("superadmin").password("admin-hash").build();
        when(securityUtils.currentUser()).thenReturn(admin);
        when(passwordEncoder.matches("Admin@123", "admin-hash")).thenReturn(true);
        when(userRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> userService.resetPassword(missingId, "Admin@123", "NewSecret@123"));
    }
}
