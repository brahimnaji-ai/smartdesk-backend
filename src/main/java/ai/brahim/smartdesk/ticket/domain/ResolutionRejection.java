package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

public record ResolutionRejection(String reason) {
    public ResolutionRejection {
        Objects.requireNonNull(reason, "reason");
        if (reason.isBlank()) throw new IllegalArgumentException("reason must not be blank");
        if (reason.length() > 1000) throw new IllegalArgumentException("reason must be at most 1000 characters");
    }
}
