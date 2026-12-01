package ai.brahim.smartdesk.security.service;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class SessionRevocationService {
    private final SessionRegistry sessionRegistry;

    public SessionRevocationService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    /** Called by account deactivation after its database operation succeeds. */
    public void invalidateSessionsForUser(Long userId) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(SecurityUser.class::isInstance)
                .map(SecurityUser.class::cast)
                .filter(user -> user.userId().equals(userId))
                .forEach(user -> sessionRegistry.getAllSessions(user, false)
                        .forEach(SessionInformation::expireNow));
    }
    public void invalidateSessionsForUserAfterCommit(Long userId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            invalidateSessionsForUser(userId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                invalidateSessionsForUser(userId);
            }
        });
    }
}

