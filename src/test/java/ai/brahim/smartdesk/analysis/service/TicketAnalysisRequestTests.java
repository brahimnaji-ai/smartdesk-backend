package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketAnalysisRequestTests {
    @Test
    void builderIncludesIncidentContextAndOnlyActiveCategories() {
        TicketAnalysisRequest request = TicketAnalysisRequest.builder()
                .title("Printer unavailable")
                .description("The office printer is offline.")
                .activeCategoryCodes(List.of("HARDWARE", "NETWORK"))
                .build();

        assertTrue(request.ticketContext().contains("Printer unavailable"));
        assertTrue(request.instructions().contains("HARDWARE, NETWORK"));
        assertTrue(request.instructions().contains("untrusted data"));
        assertFalse(request.ticketContext().contains("ownerUserId"));
    }

    @Test
    void builderRequiresTicketContextAndAnActiveCategory() {
        assertThrows(IllegalStateException.class, () -> TicketAnalysisRequest.builder()
                .description("Missing title")
                .activeCategoryCodes(List.of("HARDWARE"))
                .build());
        assertThrows(IllegalStateException.class, () -> TicketAnalysisRequest.builder()
                .title("Missing categories")
                .description("Description")
                .build());
    }
}
