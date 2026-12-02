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
public class CommentAddedNotificationCreator extends NotificationCreator {
    public CommentAddedNotificationCreator(NotificationRepository notificationRepository) {
        super(notificationRepository);
    }

    @Override
    public Set<TicketNotificationEvent.Type> supportedTypes() {
        return Set.of(TicketNotificationEvent.Type.COMMENT_ADDED);
    }

    @Override
    protected Collection<Long> recipients(TicketNotificationEvent event) {
        return Arrays.asList(event.ownerUserId(), event.assignedTechnicianUserId()).stream()
                .filter(Objects::nonNull).filter(userId -> !userId.equals(event.actorUserId())).toList();
    }

    @Override
    protected NotificationEntity createNotification(TicketNotificationEvent event, long recipientUserId) {
        return NotificationEntity.create(event.ticketId(), recipientUserId, event.eventId(),
                event.type().name(), "A new comment was added to ticket #" + event.ticketId() + ".");
    }
}
