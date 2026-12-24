package com.farmermanagement.auth.dto;

import com.farmermanagement.auth.entity.RoleName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 6, max = 100) String newPassword
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 80) String username,
            @Size(max = 500) String profilePhoto
    ) {
    }

    public record AuthResponse(
            String accessToken,
            String tokenType,
            UUID userId,
            String fullName,
            String username,
            String profilePhoto,
            Set<RoleName> roles
    ) {
    }
}
