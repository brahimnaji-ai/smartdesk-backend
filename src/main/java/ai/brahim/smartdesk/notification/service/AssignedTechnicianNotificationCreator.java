package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;

@Component
public class AssignedTechnicianNotificationCreator extends NotificationCreator {
    public AssignedTechnicianNotificationCreator(NotificationRepository notificationRepository) {
        super(notificationRepository);
    }

    @Override
    public Set<TicketNotificationEvent.Type> supportedTypes() {
        return Set.of(TicketNotificationEvent.Type.TICKET_REJECTED,
                TicketNotificationEvent.Type.TICKET_MANUALLY_CLOSED);
    }

    @Override
    protected Collection<Long> recipients(TicketNotificationEvent event) {
        return Collections.singleton(event.assignedTechnicianUserId());
    }

    @Override
    protected NotificationEntity createNotification(TicketNotificationEvent event, long recipientUserId) {
        String message = event.type() == TicketNotificationEvent.Type.TICKET_REJECTED
                ? "The resolution of ticket #" + event.ticketId() + " was rejected."
                : "Ticket #" + event.ticketId() + " was closed by the employee.";
        return NotificationEntity.create(event.ticketId(), recipientUserId, event.eventId(),
                event.type().name(), message);
    }
}
