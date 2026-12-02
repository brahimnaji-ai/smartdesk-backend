package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import org.springframework.stereotype.Component;

import java.util.List;

/** Small application-level Subject; observers execute synchronously in the caller's transaction. */
@Component
public class TicketEventPublisher {
    private final List<TicketEventObserver> observers;

    public TicketEventPublisher(List<TicketEventObserver> observers) {
        this.observers = List.copyOf(observers);
    }

    public void publish(TicketNotificationEvent event) {
        observers.forEach(observer -> observer.onEvent(event));
    }
}
