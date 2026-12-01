package ai.brahim.smartdesk.security.service;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.domain.UserCredentials;
import ai.brahim.smartdesk.security.persistence.UserCredentialsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordChangeServiceTests {
    private UserCredentialsRepository repository;
    private BCryptPasswordEncoder encoder;
    private PasswordChangeService service;
    private SecurityUser user;

    @BeforeEach
    void setUp() {
        repository = mock(UserCredentialsRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new PasswordChangeService(repository, encoder);
        user = new SecurityUser(new UserCredentials(7L, "person@example.test",
                encoder.encode("temporary-secret"), "EMPLOYEE", true, true));
    }

    @Test
    void changesTemporaryPasswordAndClearsFirstLoginRequirement() {
        when(repository.updatePassword(eq(7L), anyString())).thenReturn(true);

        SecurityUser updated = service.changePassword(user, "temporary-secret", "new-secure-password");

        assertFalse(updated.mustChangePassword());
        assertTrue(encoder.matches("new-secure-password", updated.getPassword()));
        assertEquals("ROLE_EMPLOYEE", updated.getAuthorities().iterator().next().getAuthority());
        verify(repository).updatePassword(eq(7L), argThat(hash -> hash.length() == 60));
    }

    @Test
    void rejectsIncorrectCurrentPassword() {
        assertThrows(BadCredentialsException.class,
                () -> service.changePassword(user, "wrong-current", "new-secure-password"));
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsShortAndOverBcryptByteLimitPasswords() {
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword(user, "temporary-secret", "short"));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword(user, "temporary-secret", "�".repeat(37)));
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsWhenAccountWasDeactivatedBeforePasswordUpdate() {
        when(repository.updatePassword(eq(7L), anyString())).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> service.changePassword(user, "temporary-secret", "new-secure-password"));
    }
}

