package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

/** Assignment values already selected and validated for a lifecycle operation. */
public record TicketAssignment(long technicianUserId, long categoryId, TicketPriority priority, String reason) {
    public TicketAssignment {
        if (technicianUserId <= 0) throw new IllegalArgumentException("technicianUserId must be positive");
        if (categoryId <= 0) throw new IllegalArgumentException("categoryId must be positive");
        Objects.requireNonNull(priority, "priority");
        if (reason != null && reason.length() > 1000) throw new IllegalArgumentException("reason must be at most 1000 characters");
    }
}
