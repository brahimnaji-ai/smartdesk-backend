package ai.brahim.smartdesk.notification.domain;

import java.util.Objects;

/** Domain event emitted inside the ticket operation's Oracle transaction. */
public record TicketNotificationEvent(
        long ticketId,
        String eventId,
        Type type,
        Long ownerUserId,
        Long assignedTechnicianUserId,
        Long previousTechnicianUserId,
        Long actorUserId) {

    public TicketNotificationEvent {
        if (ticketId <= 0) throw new IllegalArgumentException("ticketId must be positive");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(type, "type");
        if (eventId.isBlank()) throw new IllegalArgumentException("eventId must not be blank");
    }

    public enum Type {
        TICKET_CREATED,
        TICKET_ASSIGNED,
        TICKET_REASSIGNED,
        TICKET_STARTED,
        TICKET_RESOLVED,
        TICKET_REJECTED,
        TICKET_MANUALLY_CLOSED,
        COMMENT_ADDED
    }
}
