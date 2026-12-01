package ai.brahim.smartdesk.security.service;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.domain.UserCredentials;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class SessionRevocationServiceTests {
    @Test
    void expiresEverySessionForTheTargetUserOnly() {
        SessionRegistry registry = mock(SessionRegistry.class);
        SecurityUser target = user(1L);
        SecurityUser other = user(2L);
        SessionInformation session = mock(SessionInformation.class);
        when(registry.getAllPrincipals()).thenReturn(List.of(target, other));
        when(registry.getAllSessions(target, false)).thenReturn(List.of(session));
        when(registry.getAllSessions(other, false)).thenReturn(List.of());

        new SessionRevocationService(registry).invalidateSessionsForUser(1L);

        verify(session).expireNow();
        verify(registry, never()).getAllSessions(other, false);
    }

    @Test
    void bcryptHashVerifiesPasswordAndDoesNotStorePlainText() {
        org.springframework.security.crypto.password.PasswordEncoder encoder =
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        String hash = encoder.encode("a-long-enough-password");

        assertTrue(hash.length() == 60);
        assertTrue(encoder.matches("a-long-enough-password", hash));
        assertTrue(!hash.equals("a-long-enough-password"));
    }

    private static SecurityUser user(Long id) {
        return new SecurityUser(new UserCredentials(id, "person" + id + "@example.test",
                "not-a-real-hash", "EMPLOYEE", true, false));
    }
}

