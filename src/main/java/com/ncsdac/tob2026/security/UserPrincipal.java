package com.ncsdac.tob2026.security;

import com.ncsdac.tob2026.model.AppUser;
import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.model.enums.Role;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Getter
public class UserPrincipal implements UserDetails {

        private final UUID userId;
        private final String username;
        private final String password;
        private final Role role;
        private final Set<AgeLevel> allowedAgeLevels;
        private final boolean active;

        public UserPrincipal(AppUser user) {
            this.userId = user.getId();
            this.username = user.getUsername();
            this.password = user.getPasswordHash();
            this.role = user.getRole();
            this.allowedAgeLevels = user.getAllowedAgeLevels();
            this.active = user.isActive();
        }

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
        }

        @Override public boolean isAccountNonExpired() { return true; }
        @Override public boolean isAccountNonLocked() { return active; }
        @Override public boolean isCredentialsNonExpired() { return true; }
        @Override public boolean isEnabled() { return active; }

}
