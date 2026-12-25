package com.farmermanagement.config;

import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.entity.UserRole;
import com.farmermanagement.auth.repository.RoleRepository;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(Role.builder().name(roleName).build()));
        }

        if (userRepository.count() == 0) {
            User admin = userRepository.save(User.builder()
                    .fullName("System Super Admin")
                    .username("superadmin")
                    .password(passwordEncoder.encode("Admin@123"))
                    .isActive(true)
                    .build());

            Role superAdminRole = roleRepository.findByName(RoleName.SUPER_ADMIN)
                    .orElseThrow();
            userRoleRepository.save(UserRole.builder()
                    .user(admin)
                    .role(superAdminRole)
                    .build());
        }
    }
}
