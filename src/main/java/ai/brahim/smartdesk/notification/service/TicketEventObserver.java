package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;

public interface TicketEventObserver {
    void onEvent(TicketNotificationEvent event);
}
