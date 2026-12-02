package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Factory Method base class for event-specific persistent notification creation. */
public abstract class NotificationCreator {
    private final NotificationRepository notificationRepository;

    protected NotificationCreator(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public abstract Set<TicketNotificationEvent.Type> supportedTypes();

    protected abstract Collection<Long> recipients(TicketNotificationEvent event);

    protected abstract NotificationEntity createNotification(TicketNotificationEvent event, long recipientUserId);

    public final void createFor(TicketNotificationEvent event) {
        Set<Long> distinctRecipients = new LinkedHashSet<>(recipients(event));
        distinctRecipients.remove(null);
        var notifications = distinctRecipients.stream()
                .filter(recipientId -> !notificationRepository
                        .existsByEventIdAndRecipientUserId(event.eventId(), recipientId))
                .map(recipientId -> createNotification(event, recipientId))
                .toList();
        if (!notifications.isEmpty()) notificationRepository.saveAll(notifications);
    }
}
