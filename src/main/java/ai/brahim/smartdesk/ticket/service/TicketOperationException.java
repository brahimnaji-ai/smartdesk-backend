package ai.brahim.smartdesk.ticket.service;

import org.springframework.http.HttpStatus;

public final class TicketOperationException extends RuntimeException {
    private final String code;
    private final HttpStatus status;

    public TicketOperationException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
}
