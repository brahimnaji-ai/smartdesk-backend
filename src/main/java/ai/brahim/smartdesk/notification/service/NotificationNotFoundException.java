package ai.brahim.smartdesk.notification.service;

public final class NotificationNotFoundException extends RuntimeException {
    public NotificationNotFoundException() {
        super("Notification not found");
    }
}
