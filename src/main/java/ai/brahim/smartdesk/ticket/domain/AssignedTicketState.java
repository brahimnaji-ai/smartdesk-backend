package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

final class AssignedTicketState implements TicketState {
    @Override public TicketStatus status() { return TicketStatus.ASSIGNED; }

    @Override
    public TicketStatus reassign(TicketAssignment assignment) {
        Objects.requireNonNull(assignment, "assignment");
        requireReason(assignment.reason());
        return TicketStatus.ASSIGNED;
    }

    @Override public TicketStatus start() { return TicketStatus.IN_PROGRESS; }

    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Reassignment reason is required");
    }
}
