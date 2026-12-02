package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.InvalidAnalysisResponseException;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRecommendation;
import ai.brahim.smartdesk.ticket.domain.TicketPriority;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketAnalysisRecommendationValidatorTests {
    private final TicketAnalysisRecommendationValidator validator = new TicketAnalysisRecommendationValidator();

    @Test
    void acceptsStructuredOutputOnlyForActiveCategoriesAndValidBounds() {
        TicketAnalysisRecommendation result = validator.validate(valid("HARDWARE"), Set.of("HARDWARE", "SOFTWARE"));

        assertEquals("HARDWARE", result.suggestedCategoryCode());
        assertEquals(TicketPriority.MEDIUM, result.suggestedPriority());
        assertEquals(2, result.suggestedActions().size());
    }

    @Test
    void rejectsInactiveCategoryAndMalformedRecommendation() {
        assertThrows(InvalidAnalysisResponseException.class,
                () -> validator.validate(valid("UNKNOWN"), Set.of("HARDWARE")));
        assertThrows(InvalidAnalysisResponseException.class,
                () -> validator.validate(new TicketAnalysisRecommendation("HARDWARE", TicketPriority.HIGH,
                        " ", List.of("Check the device"), 0.8), Set.of("HARDWARE")));
        assertThrows(InvalidAnalysisResponseException.class,
                () -> validator.validate(new TicketAnalysisRecommendation("HARDWARE", TicketPriority.HIGH,
                        "Summary", List.of("Check the device"), 1.2), Set.of("HARDWARE")));
    }

    @Test
    void rejectsMissingAndExcessiveActions() {
        assertThrows(InvalidAnalysisResponseException.class,
                () -> validator.validate(new TicketAnalysisRecommendation("HARDWARE", TicketPriority.HIGH,
                        "Summary", List.of(), 0.5), Set.of("HARDWARE")));
        assertThrows(InvalidAnalysisResponseException.class,
                () -> validator.validate(new TicketAnalysisRecommendation("HARDWARE", TicketPriority.HIGH,
                        "Summary", List.of("a", "b", "c", "d", "e", "f"), 0.5), Set.of("HARDWARE")));
    }

    private static TicketAnalysisRecommendation valid(String category) {
        return new TicketAnalysisRecommendation(category, TicketPriority.MEDIUM, "Check the power and restart the device.",
                List.of("Check the power cable", "Restart the device"), 0.82);
    }
}
