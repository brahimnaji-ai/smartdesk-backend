package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

final class OpenTicketState implements TicketState {
    @Override public TicketStatus status() { return TicketStatus.OPEN; }

    @Override
    public TicketStatus assign(TicketAssignment assignment) {
        Objects.requireNonNull(assignment, "assignment");
        return TicketStatus.ASSIGNED;
    }
}
