package ai.brahim.smartdesk.security.domain;

public record UserCredentials(
        Long userId,
        String email,
        String passwordHash,
        String role,
        boolean enabled,
        boolean mustChangePassword) {
}

