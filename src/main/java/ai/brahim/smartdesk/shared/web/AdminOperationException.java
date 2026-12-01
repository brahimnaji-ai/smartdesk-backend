package ai.brahim.smartdesk.shared.web;

import org.springframework.http.HttpStatus;

public class AdminOperationException extends RuntimeException {
    private final String code;
    private final HttpStatus status;

    public AdminOperationException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
}

