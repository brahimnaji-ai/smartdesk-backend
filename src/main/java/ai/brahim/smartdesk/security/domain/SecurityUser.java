package ai.brahim.smartdesk.security.domain;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class SecurityUser implements UserDetails {
    public static final String PASSWORD_CHANGE_REQUIRED = "PASSWORD_CHANGE_REQUIRED";

    private final Long userId;
    private final String email;
    private final String passwordHash;
    private final String role;
    private final boolean enabled;
    private final boolean mustChangePassword;

    public SecurityUser(UserCredentials credentials) {
        this(credentials.userId(), credentials.email(), credentials.passwordHash(), credentials.role(),
                credentials.enabled(), credentials.mustChangePassword());
    }

    private SecurityUser(Long userId, String email, String passwordHash, String role,
                         boolean enabled, boolean mustChangePassword) {
        this.userId = Objects.requireNonNull(userId);
        this.email = Objects.requireNonNull(email);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.role = Objects.requireNonNull(role);
        this.enabled = enabled;
        this.mustChangePassword = mustChangePassword;
    }

    public Long userId() {
        return userId;
    }

    public String email() {
        return email;
    }

    public String role() {
        return role;
    }

    public boolean mustChangePassword() {
        return mustChangePassword;
    }

    public SecurityUser withPassword(String newPasswordHash) {
        return new SecurityUser(userId, email, newPasswordHash, role, enabled, false);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (mustChangePassword) {
            return List.of(new SimpleGrantedAuthority(PASSWORD_CHANGE_REQUIRED));
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof SecurityUser user && userId.equals(user.userId);
    }

    @Override
    public int hashCode() {
        return userId.hashCode();
    }
}

