package ai.brahim.smartdesk.security.persistence;

import ai.brahim.smartdesk.security.domain.UserCredentials;

import java.util.Optional;

public interface UserCredentialsRepository {
    Optional<UserCredentials> findByNormalizedEmail(String email);

    boolean updatePassword(Long userId, String passwordHash);

    boolean resetPassword(Long userId, String passwordHash);
}

