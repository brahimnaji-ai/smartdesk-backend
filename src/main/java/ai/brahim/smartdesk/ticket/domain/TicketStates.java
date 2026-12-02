package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

/** Creates the State Pattern implementation corresponding to a persisted status. */
public final class TicketStates {
    private TicketStates() { }

    public static TicketState forStatus(TicketStatus status) {
        return switch (Objects.requireNonNull(status, "status")) {
            case OPEN -> new OpenTicketState();
            case ASSIGNED -> new AssignedTicketState();
            case IN_PROGRESS -> new InProgressTicketState();
            case RESOLVED -> new ResolvedTicketState();
            case CLOSED -> new ClosedTicketState();
        };
    }
}
