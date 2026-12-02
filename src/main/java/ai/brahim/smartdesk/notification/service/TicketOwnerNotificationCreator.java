package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

@Component
public class TicketOwnerNotificationCreator extends NotificationCreator {
    public TicketOwnerNotificationCreator(NotificationRepository notificationRepository) {
        super(notificationRepository);
    }

    @Override
    public Set<TicketNotificationEvent.Type> supportedTypes() {
        return Set.of(TicketNotificationEvent.Type.TICKET_STARTED,
                TicketNotificationEvent.Type.TICKET_RESOLVED);
    }

    @Override
    protected Collection<Long> recipients(TicketNotificationEvent event) {
        return java.util.Collections.singleton(event.ownerUserId());
    }

    @Override
    protected NotificationEntity createNotification(TicketNotificationEvent event, long recipientUserId) {
        String message = event.type() == TicketNotificationEvent.Type.TICKET_STARTED
                ? "Work has started on ticket #" + event.ticketId() + "."
                : "Ticket #" + event.ticketId() + " has been marked as resolved.";
        return NotificationEntity.create(event.ticketId(), recipientUserId, event.eventId(),
                event.type().name(), message);
    }
}
