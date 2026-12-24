package com.farmermanagement.security;

import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.common.exception.UnauthorizedException;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SecurityUtils {

    private final UserRepository userRepository;

    public AuthenticatedUser currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser principal)) {
            throw new UnauthorizedException("Authentication is required");
        }
        return principal;
    }

    public UUID currentUserId() {
        return currentPrincipal().getId();
    }

    public User currentUser() {
        UUID userId = currentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    public boolean hasRole(RoleName role) {
        return currentPrincipal().hasRole(role);
    }

    public void requireAnyRole(RoleName... allowedRoles) {
        AuthenticatedUser user = currentPrincipal();
        for (RoleName role : allowedRoles) {
            if (user.hasRole(role)) {
                return;
            }
        }
        throw new ForbiddenOperationException("You do not have permission to perform this operation");
    }
}
