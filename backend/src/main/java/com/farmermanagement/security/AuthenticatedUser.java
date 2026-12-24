package com.farmermanagement.security;

import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

@Getter
public class AuthenticatedUser implements UserDetails {

    private final UUID id;
    private final String fullName;
    private final String username;
    private final String password;
    private final boolean active;
    private final Set<RoleName> roles;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(UUID id, String fullName, String username, String password, boolean active,
                             Set<RoleName> roles) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.password = password;
        this.active = active;
        this.roles = Set.copyOf(roles);
        this.authorities = roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList();
    }

    public boolean hasRole(RoleName roleName) {
        return roles.contains(roleName);
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
