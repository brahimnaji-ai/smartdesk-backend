package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.PermanentAnalysisFailureException;
import ai.brahim.smartdesk.analysis.domain.TemporaryAnalysisFailureException;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRecommendation;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRequest;
import ai.brahim.smartdesk.analysis.domain.TicketAnalyzer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "smartdesk.ai.enabled", havingValue = "true")
public class GeminiTicketAnalyzer implements TicketAnalyzer {
    private final ChatClient chatClient;

    public GeminiTicketAnalyzer(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @Override
    public TicketAnalysisRecommendation analyze(TicketAnalysisRequest request) {
        try {
            return chatClient.prompt()
                    .system(request.instructions())
                    .user(request.ticketContext())
                    .call()
                    .entity(TicketAnalysisRecommendation.class);
        } catch (TransientAiException exception) {
            throw new TemporaryAnalysisFailureException("Gemini reported a temporary failure", exception);
        } catch (NonTransientAiException exception) {
            throw new PermanentAnalysisFailureException("Gemini rejected the analysis request", exception);
        } catch (RuntimeException exception) {
            throw new TemporaryAnalysisFailureException("Gemini request failed unexpectedly", exception);
        }
    }
}
