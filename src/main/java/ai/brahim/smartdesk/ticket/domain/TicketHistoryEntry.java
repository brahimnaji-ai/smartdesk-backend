package ai.brahim.smartdesk.ticket.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

/** Immutable history snapshot. Oracle triggers own persisted history creation. */
public record TicketHistoryEntry(
        long ticketId,
        String eventType,
        TicketStatus previousStatus,
        TicketStatus newStatus,
        Long actorUserId,
        String reason,
        OffsetDateTime occurredAt) {
    public TicketHistoryEntry {
        if (ticketId <= 0) throw new IllegalArgumentException("ticketId must be positive");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (eventType.isBlank()) throw new IllegalArgumentException("eventType must not be blank");
        if (reason != null && reason.length() > 1000) throw new IllegalArgumentException("reason must be at most 1000 characters");
    }
}
