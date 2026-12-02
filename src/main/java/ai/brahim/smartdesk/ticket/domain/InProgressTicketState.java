package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

final class InProgressTicketState implements TicketState {
    @Override public TicketStatus status() { return TicketStatus.IN_PROGRESS; }

    @Override
    public TicketStatus reassign(TicketAssignment assignment) {
        Objects.requireNonNull(assignment, "assignment");
        if (assignment.reason() == null || assignment.reason().isBlank()) {
            throw new IllegalArgumentException("Reassignment reason is required");
        }
        return TicketStatus.ASSIGNED;
    }

    @Override
    public TicketStatus resolve(TicketResolution resolution) {
        Objects.requireNonNull(resolution, "resolution");
        return TicketStatus.RESOLVED;
    }
}
