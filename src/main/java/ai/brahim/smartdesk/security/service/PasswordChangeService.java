package ai.brahim.smartdesk.security.service;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.persistence.UserCredentialsRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class PasswordChangeService {
    private final UserCredentialsRepository credentialsRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordChangeService(UserCredentialsRepository credentialsRepository, PasswordEncoder passwordEncoder) {
        this.credentialsRepository = credentialsRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public SecurityUser changePassword(SecurityUser user, String currentPassword, String newPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadCredentialsException("Invalid current password");
        }
        int byteLength = newPassword.getBytes(StandardCharsets.UTF_8).length;
        int characterLength = newPassword.codePointCount(0, newPassword.length());
        if (characterLength < 12 || byteLength > 72) {
            throw new IllegalArgumentException("Password must contain at least 12 characters and at most 72 UTF-8 bytes");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("New password must differ from the current password");
        }
        String encodedPassword = passwordEncoder.encode(newPassword);
        if (!credentialsRepository.updatePassword(user.userId(), encodedPassword)) {
            throw new BadCredentialsException("Account is no longer active");
        }
        return user.withPassword(encodedPassword);
    }
}

