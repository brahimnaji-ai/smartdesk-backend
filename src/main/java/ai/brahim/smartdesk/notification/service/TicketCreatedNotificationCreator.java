package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import ai.brahim.smartdesk.user.domain.UserEntity;
import ai.brahim.smartdesk.user.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

@Component
public class TicketCreatedNotificationCreator extends NotificationCreator {
    private final UserRepository userRepository;

    public TicketCreatedNotificationCreator(NotificationRepository notificationRepository,
                                            UserRepository userRepository) {
        super(notificationRepository);
        this.userRepository = userRepository;
    }

    @Override
    public Set<TicketNotificationEvent.Type> supportedTypes() {
        return Set.of(TicketNotificationEvent.Type.TICKET_CREATED);
    }

    @Override
    protected Collection<Long> recipients(TicketNotificationEvent event) {
        return userRepository.findAllByRoleAndActiveOrderByUserIdAsc("ADMIN", "Y").stream()
                .map(UserEntity::getUserId).toList();
    }

    @Override
    protected NotificationEntity createNotification(TicketNotificationEvent event, long recipientUserId) {
        return NotificationEntity.create(event.ticketId(), recipientUserId, event.eventId(),
                event.type().name(), "A new ticket #" + event.ticketId() + " has been created.");
    }
}
