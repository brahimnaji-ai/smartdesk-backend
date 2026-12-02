package ai.brahim.smartdesk.ticket.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

/** Immutable comment value; whether the ticket is still open for comments is checked under Oracle lock. */
public record TicketComment(long ticketId, long authorUserId, String content, OffsetDateTime createdAt) {
    public TicketComment {
        if (ticketId <= 0 || authorUserId <= 0) throw new IllegalArgumentException("ticketId and authorUserId must be positive");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(createdAt, "createdAt");
        if (content.isBlank()) throw new IllegalArgumentException("content must not be blank");
    }
}
