package ai.brahim.smartdesk.analysis.domain;

public final class InvalidAnalysisResponseException extends RuntimeException {
    public InvalidAnalysisResponseException(String message) { super(message); }
    public InvalidAnalysisResponseException(String message, Throwable cause) { super(message, cause); }
}
