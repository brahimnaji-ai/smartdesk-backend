package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationReadStatus;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.domain.UserCredentials;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTests {
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final NotificationService service = new NotificationService(repository);

    @Test
    void listAndMarkReadAlwaysScopeQueriesToTheAuthenticatedRecipient() {
        SecurityUser employee = actor(7L);
        when(repository.findAllByRecipientUserIdAndReadStatusOrderByCreatedAtDescNotificationIdDesc(
                7L, "UNREAD", PageRequest.of(0, 20))).thenReturn(new PageImpl<>(List.of()));
        when(repository.markAsRead(15L, 7L)).thenReturn(1);

        service.listMine(employee, NotificationReadStatus.UNREAD, 0, 20);
        service.markRead(employee, 15L);

        verify(repository).findAllByRecipientUserIdAndReadStatusOrderByCreatedAtDescNotificationIdDesc(
                7L, "UNREAD", PageRequest.of(0, 20));
        verify(repository).markAsRead(15L, 7L);
    }

    @Test
    void markingAnotherRecipientsNotificationReturnsNotFound() {
        when(repository.markAsRead(15L, 7L)).thenReturn(0);
        when(repository.existsByNotificationIdAndRecipientUserId(15L, 7L)).thenReturn(false);

        assertThrows(NotificationNotFoundException.class, () -> service.markRead(actor(7L), 15L));
        verify(repository).existsByNotificationIdAndRecipientUserId(15L, 7L);
    }

    @Test
    void repeatedMarkReadIsIdempotentForTheOwner() {
        when(repository.markAsRead(15L, 7L)).thenReturn(0);
        when(repository.existsByNotificationIdAndRecipientUserId(15L, 7L)).thenReturn(true);

        service.markRead(actor(7L), 15L);
    }

    private static SecurityUser actor(long userId) {
        return new SecurityUser(new UserCredentials(userId, "user@example.test", "hash", "EMPLOYEE", true, false));
    }
}
