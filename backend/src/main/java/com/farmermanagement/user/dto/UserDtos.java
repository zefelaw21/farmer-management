package com.farmermanagement.user.dto;

import com.farmermanagement.auth.entity.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 80) String username,
            @NotBlank @Size(min = 6, max = 100) String password,
            @Size(max = 20) String phoneNumber,
            @Email @Size(max = 150) String email,
            @Size(max = 500) String profilePhoto,
            @NotEmpty Set<RoleName> roles
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Size(max = 20) String phoneNumber,
            @Email @Size(max = 150) String email,
            @Size(max = 500) String profilePhoto,
            @NotEmpty Set<RoleName> roles,
            @Size(min = 6, max = 100) String newPassword,
            String adminPassword
    ) {
    }

    public record UpdateUserStatusRequest(@NotNull Boolean isActive) {
    }

    public record ResetUserPasswordRequest(
            @NotBlank String adminPassword,
            @NotBlank @Size(min = 6, max = 100) String newPassword
    ) {
    }

    public record UserResponse(
            UUID id,
            String fullName,
            String username,
            String phoneNumber,
            String email,
            String profilePhoto,
            Boolean isActive,
            Set<RoleName> roles,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }
}
