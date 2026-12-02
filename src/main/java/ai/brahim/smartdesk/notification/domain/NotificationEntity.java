package ai.brahim.smartdesk.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "NOTIFICATIONS", schema = "SMARTDESK_OWNER")
public class NotificationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "NOTIFICATION_ID", nullable = false, precision = 19, updatable = false)
    private Long notificationId;

    @Column(name = "TICKET_ID", nullable = false, precision = 19, updatable = false)
    private Long ticketId;

    @Column(name = "RECIPIENT_USER_ID", nullable = false, precision = 19, updatable = false)
    private Long recipientUserId;

    @Column(name = "EVENT_ID", nullable = false, length = 36, updatable = false)
    private String eventId;

    @Column(name = "EVENT_TYPE", nullable = false, length = 32, updatable = false)
    private String eventType;

    @Column(name = "MESSAGE", nullable = false, length = 1000, updatable = false)
    private String message;

    @Column(name = "READ_STATUS", nullable = false, length = 8, insertable = false)
    private String readStatus;

    @Column(name = "CREATED_AT", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "READ_AT", insertable = false)
    private OffsetDateTime readAt;

    protected NotificationEntity() { }

    public static NotificationEntity create(long ticketId, long recipientUserId, String eventId,
                                            String eventType, String message) {
        NotificationEntity notification = new NotificationEntity();
        notification.ticketId = ticketId;
        notification.recipientUserId = recipientUserId;
        notification.eventId = eventId;
        notification.eventType = eventType;
        notification.message = message;
        return notification;
    }

    public Long getNotificationId() { return notificationId; }
    public Long getTicketId() { return ticketId; }
    public Long getRecipientUserId() { return recipientUserId; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getMessage() { return message; }
    public String getReadStatus() { return readStatus; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getReadAt() { return readAt; }
}

