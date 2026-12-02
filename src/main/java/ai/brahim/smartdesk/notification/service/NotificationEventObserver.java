package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class NotificationEventObserver implements TicketEventObserver {
    private final Map<TicketNotificationEvent.Type, NotificationCreator> creators;

    public NotificationEventObserver(List<NotificationCreator> notificationCreators) {
        Map<TicketNotificationEvent.Type, NotificationCreator> byType =
                new EnumMap<>(TicketNotificationEvent.Type.class);
        for (NotificationCreator creator : notificationCreators) {
            for (TicketNotificationEvent.Type type : creator.supportedTypes()) {
                if (byType.putIfAbsent(type, creator) != null) {
                    throw new IllegalStateException("Multiple notification creators registered for " + type);
                }
            }
        }
        this.creators = Map.copyOf(byType);
    }

    @Override
    public void onEvent(TicketNotificationEvent event) {
        NotificationCreator creator = creators.get(event.type());
        if (creator == null) throw new IllegalStateException("No notification creator registered for " + event.type());
        creator.createFor(event);
    }
}
