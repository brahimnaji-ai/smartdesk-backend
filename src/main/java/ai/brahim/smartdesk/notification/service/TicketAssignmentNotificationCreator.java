package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;

@Component
public class TicketAssignmentNotificationCreator extends NotificationCreator {
    public TicketAssignmentNotificationCreator(NotificationRepository notificationRepository) {
        super(notificationRepository);
    }

    @Override
    public Set<TicketNotificationEvent.Type> supportedTypes() {
        return Set.of(TicketNotificationEvent.Type.TICKET_ASSIGNED,
                TicketNotificationEvent.Type.TICKET_REASSIGNED);
    }

    @Override
    protected Collection<Long> recipients(TicketNotificationEvent event) {
        return Arrays.asList(event.assignedTechnicianUserId(), event.previousTechnicianUserId())
                .stream().filter(Objects::nonNull).toList();
    }

    @Override
    protected NotificationEntity createNotification(TicketNotificationEvent event, long recipientUserId) {
        String message = event.type() == TicketNotificationEvent.Type.TICKET_ASSIGNED
                ? "Ticket #" + event.ticketId() + " has been assigned to you."
                : "Ticket #" + event.ticketId() + " was reassigned.";
        return NotificationEntity.create(event.ticketId(), recipientUserId, event.eventId(),
                event.type().name(), message);
    }
}
