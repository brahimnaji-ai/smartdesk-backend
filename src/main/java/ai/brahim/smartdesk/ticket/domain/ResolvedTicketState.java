package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

final class ResolvedTicketState implements TicketState {
    @Override public TicketStatus status() { return TicketStatus.RESOLVED; }
    @Override public TicketStatus acceptResolution() { return TicketStatus.CLOSED; }

    @Override
    public TicketStatus rejectResolution(ResolutionRejection rejection) {
        Objects.requireNonNull(rejection, "rejection");
        return TicketStatus.IN_PROGRESS;
    }

    @Override public TicketStatus automaticallyClose() { return TicketStatus.CLOSED; }
}
