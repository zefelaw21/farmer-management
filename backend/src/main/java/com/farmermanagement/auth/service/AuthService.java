package com.farmermanagement.auth.service;

import com.farmermanagement.auth.dto.AuthDtos.AuthResponse;
import com.farmermanagement.auth.dto.AuthDtos.ChangePasswordRequest;
import com.farmermanagement.auth.dto.AuthDtos.LoginRequest;
import com.farmermanagement.auth.dto.AuthDtos.UpdateProfileRequest;

import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ConflictException;
import com.farmermanagement.security.AuthenticatedUser;
import com.farmermanagement.security.JwtService;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SecurityUtils securityUtils;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);
        User user = userRepository.findById(principal.getId()).orElse(null);
        return new AuthResponse(
                token,
                "Bearer",
                principal.getId(),
                principal.getFullName(),
                principal.getUsername(),
                user != null ? user.getProfilePhoto() : null,
                principal.getRoles()
        );
    }

    public AuthResponse currentUserProfile() {
        AuthenticatedUser principal = securityUtils.currentPrincipal();
        User user = userRepository.findById(principal.getId()).orElse(null);
        return new AuthResponse(
                null,
                "Bearer",
                principal.getId(),
                user != null ? user.getFullName() : principal.getFullName(),
                user != null ? user.getUsername() : principal.getUsername(),
                user != null ? user.getProfilePhoto() : null,
                principal.getRoles()
        );
    }

    @Transactional
    public AuthResponse updateCurrentUserProfile(UpdateProfileRequest request) {
        AuthenticatedUser principal = securityUtils.currentPrincipal();
        User user = securityUtils.currentUser();
        String nextUsername = request.username().trim();
        if (!nextUsername.equals(user.getUsername())) {
            userRepository.findByUsername(nextUsername)
                    .filter(existing -> !existing.getId().equals(user.getId()))
                    .ifPresent(existing -> {
                        throw new ConflictException("Username already exists: " + nextUsername);
                    });
        }

        user.setFullName(request.fullName().trim());
        user.setUsername(nextUsername);
        if (request.profilePhoto() != null) {
            user.setProfilePhoto(!request.profilePhoto().isBlank() ? request.profilePhoto().trim() : null);
        }
        User saved = userRepository.save(user);

        AuthenticatedUser updatedPrincipal = new AuthenticatedUser(
                saved.getId(),
                saved.getFullName(),
                saved.getUsername(),
                saved.getPassword(),
                Boolean.TRUE.equals(saved.getIsActive()),
                principal.getRoles()
        );
        String freshToken = jwtService.generateToken(updatedPrincipal);
        return new AuthResponse(
                freshToken,
                "Bearer",
                saved.getId(),
                saved.getFullName(),
                saved.getUsername(),
                saved.getProfilePhoto(),
                principal.getRoles()
        );
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = securityUtils.currentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessRuleException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }
}
