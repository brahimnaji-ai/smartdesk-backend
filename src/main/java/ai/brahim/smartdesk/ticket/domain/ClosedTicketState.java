package ai.brahim.smartdesk.ticket.domain;

final class ClosedTicketState implements TicketState {
    @Override public TicketStatus status() { return TicketStatus.CLOSED; }
}
