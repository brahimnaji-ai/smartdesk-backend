package ai.brahim.smartdesk.analysis.domain;

import ai.brahim.smartdesk.ticket.domain.TicketPriority;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

/** AI output contains suggestions only; it has no official ticket classification fields. */
public record TicketAnalysisRecommendation(String suggestedCategoryCode, TicketPriority suggestedPriority,
                                           String summary, List<String> suggestedActions, Double confidence) {
    public TicketAnalysisRecommendation {
        suggestedActions = suggestedActions == null ? null
                : Collections.unmodifiableList(new ArrayList<>(suggestedActions));
    }
}
