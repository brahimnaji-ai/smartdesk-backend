package ai.brahim.smartdesk.notification.domain;

import java.time.OffsetDateTime;

public record NotificationView(long notificationId, long ticketId, String eventType, String message,
                               String readStatus, OffsetDateTime createdAt, OffsetDateTime readAt) {
    public static NotificationView from(NotificationEntity notification) {
        return new NotificationView(notification.getNotificationId(), notification.getTicketId(),
                notification.getEventType(), notification.getMessage(), notification.getReadStatus(),
                notification.getCreatedAt(), notification.getReadAt());
    }
}
