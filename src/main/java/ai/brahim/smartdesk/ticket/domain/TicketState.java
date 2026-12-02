package ai.brahim.smartdesk.ticket.domain;

/**
 * Advisory Java lifecycle behavior. Oracle remains authoritative for every persisted transition.
 */
public interface TicketState {
    TicketStatus status();

    default TicketStatus assign(TicketAssignment assignment) {
        throw new InvalidTicketOperationException(status(), TicketOperation.ASSIGN);
    }

    default TicketStatus reassign(TicketAssignment assignment) {
        throw new InvalidTicketOperationException(status(), TicketOperation.REASSIGN);
    }

    default TicketStatus start() {
        throw new InvalidTicketOperationException(status(), TicketOperation.START);
    }

    default TicketStatus resolve(TicketResolution resolution) {
        throw new InvalidTicketOperationException(status(), TicketOperation.RESOLVE);
    }

    default TicketStatus acceptResolution() {
        throw new InvalidTicketOperationException(status(), TicketOperation.ACCEPT_RESOLUTION);
    }

    default TicketStatus rejectResolution(ResolutionRejection rejection) {
        throw new InvalidTicketOperationException(status(), TicketOperation.REJECT_RESOLUTION);
    }

    default TicketStatus automaticallyClose() {
        throw new InvalidTicketOperationException(status(), TicketOperation.AUTOMATIC_CLOSE);
    }
}
