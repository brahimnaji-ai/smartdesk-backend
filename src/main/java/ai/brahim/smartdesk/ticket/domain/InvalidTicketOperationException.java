package ai.brahim.smartdesk.ticket.domain;

public final class InvalidTicketOperationException extends RuntimeException {
    private final TicketStatus status;
    private final TicketOperation operation;

    public InvalidTicketOperationException(TicketStatus status, TicketOperation operation) {
        super("Operation " + operation + " is not allowed while ticket is " + status);
        this.status = status;
        this.operation = operation;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public TicketOperation getOperation() {
        return operation;
    }
}
