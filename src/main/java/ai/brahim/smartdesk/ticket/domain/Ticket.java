package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

/** Immutable ticket snapshot for domain decisions; persistence remains in the existing entity. */
public record Ticket(
        Long ticketId,
        long ownerUserId,
        Long assignedTechnicianUserId,
        Long categoryId,
        String title,
        String description,
        TicketPriority priority,
        TicketStatus status,
        String solution) {

    public Ticket {
        if (ownerUserId <= 0) throw new IllegalArgumentException("ownerUserId must be positive");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(status, "status");
        if (title.isBlank()) throw new IllegalArgumentException("title must not be blank");
        if (title.length() > 200) throw new IllegalArgumentException("title must be at most 200 characters");
        if (status == TicketStatus.OPEN && assignedTechnicianUserId != null) {
            throw new IllegalArgumentException("OPEN tickets cannot have an assigned technician");
        }
        if (status != TicketStatus.OPEN && (assignedTechnicianUserId == null || assignedTechnicianUserId <= 0)) {
            throw new IllegalArgumentException("Tickets after OPEN require an assigned technician");
        }
        if (status == TicketStatus.RESOLVED && (solution == null || solution.isBlank())) {
            throw new IllegalArgumentException("RESOLVED tickets require a written solution");
        }
    }

    /** Returns advisory transition behavior for this snapshot; Oracle validates persistence. */
    public TicketState lifecycleState() {
        return TicketStates.forStatus(status);
    }
}
