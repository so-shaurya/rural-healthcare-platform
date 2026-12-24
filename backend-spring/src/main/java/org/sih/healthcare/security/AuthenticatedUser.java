package org.sih.healthcare.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.sih.healthcare.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record AuthenticatedUser(UUID id, String name, String email, String passwordHash, boolean enabled,
                                Collection<? extends GrantedAuthority> authorities) implements UserDetails {
    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getDisplayName(), user.getUsername(), user.getPasswordHash(),
                user.isActive(), List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
    }
    @Override public String getUsername() { return email; }
    @Override public String getPassword() { return passwordHash; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public boolean isEnabled() { return enabled; }
}
