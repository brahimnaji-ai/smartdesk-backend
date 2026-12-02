package ai.brahim.smartdesk.ticket.domain;

import java.util.Objects;

public record TicketResolution(String writtenSolution) {
    public TicketResolution {
        Objects.requireNonNull(writtenSolution, "writtenSolution");
        if (writtenSolution.isBlank()) throw new IllegalArgumentException("writtenSolution must not be blank");
    }
}
