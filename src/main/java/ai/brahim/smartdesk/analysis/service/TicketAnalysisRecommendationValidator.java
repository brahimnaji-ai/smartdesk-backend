package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.InvalidAnalysisResponseException;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRecommendation;
import ai.brahim.smartdesk.ticket.domain.TicketPriority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class TicketAnalysisRecommendationValidator {
    public TicketAnalysisRecommendation validate(TicketAnalysisRecommendation recommendation,
                                                 Set<String> activeCategoryCodes) {
        if (recommendation == null) throw invalid("Gemini returned no structured recommendation");
        if (recommendation.suggestedCategoryCode() == null
                || !activeCategoryCodes.contains(recommendation.suggestedCategoryCode())) {
            throw invalid("Suggested category is not active");
        }
        if (recommendation.suggestedPriority() == null) throw invalid("Suggested priority is missing");
        if (recommendation.summary() == null || recommendation.summary().isBlank()
                || recommendation.summary().length() > 2000) {
            throw invalid("Summary must contain between 1 and 2000 characters");
        }
        List<String> actions = recommendation.suggestedActions();
        if (actions == null || actions.isEmpty() || actions.size() > 5
                || actions.stream().anyMatch(action -> action == null || action.isBlank() || action.length() > 500)) {
            throw invalid("One to five non-empty suggested actions of at most 500 characters are required");
        }
        Double confidence = recommendation.confidence();
        if (confidence == null || !Double.isFinite(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw invalid("Confidence must be between 0.0 and 1.0");
        }
        return new TicketAnalysisRecommendation(recommendation.suggestedCategoryCode(),
                TicketPriority.valueOf(recommendation.suggestedPriority().name()), recommendation.summary().trim(),
                actions.stream().map(String::trim).toList(), confidence);
    }

    private static InvalidAnalysisResponseException invalid(String message) {
        return new InvalidAnalysisResponseException(message);
    }
}
