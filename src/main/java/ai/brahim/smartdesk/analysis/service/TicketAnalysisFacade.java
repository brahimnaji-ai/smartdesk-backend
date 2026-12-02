package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.InvalidAnalysisResponseException;
import ai.brahim.smartdesk.analysis.domain.PermanentAnalysisFailureException;
import ai.brahim.smartdesk.analysis.domain.TemporaryAnalysisFailureException;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRecommendation;
import ai.brahim.smartdesk.analysis.domain.TicketAnalyzer;
import io.micrometer.core.instrument.Timer;
import tools.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Set;

/** Coordinates a persisted claim, an external Gemini call and a compare-and-set result write. */
@Service
@ConditionalOnProperty(name = "smartdesk.ai.enabled", havingValue = "true")
public class TicketAnalysisFacade {
    private static final Logger log = LoggerFactory.getLogger(TicketAnalysisFacade.class);
    private final AnalysisPersistenceService persistence;
    private final AnalysisRequestFactory requestFactory;
    private final TicketAnalyzer ticketAnalyzer;
    private final TicketAnalysisRecommendationValidator validator;
    private final ObjectMapper objectMapper;
    private final AiAnalysisMetrics metrics;

    public TicketAnalysisFacade(AnalysisPersistenceService persistence, AnalysisRequestFactory requestFactory,
                                TicketAnalyzer ticketAnalyzer, TicketAnalysisRecommendationValidator validator,
                                ObjectMapper objectMapper, AiAnalysisMetrics metrics) {
        this.persistence = persistence;
        this.requestFactory = requestFactory;
        this.ticketAnalyzer = ticketAnalyzer;
        this.validator = validator;
        this.objectMapper = objectMapper;
        this.metrics = metrics;
    }

    public void processNext() {
        int recovered = persistence.recoverExpiredClaims();
        if (recovered > 0) log.warn("Recovered {} expired AI analysis claim(s)", recovered);
        persistence.claimNext().ifPresent(this::analyze);
    }

    private void analyze(AnalysisClaim claim) {
        metrics.recordAttempt();
        var request = requestFactory.forTicket(claim.ticketId());
        TicketAnalysisRecommendation recommendation;
        Timer.Sample providerCall = metrics.startProviderCall();
        try {
            recommendation = ticketAnalyzer.analyze(request);
        } catch (TemporaryAnalysisFailureException exception) {
            metrics.recordError();
            persistence.retryOrFail(claim, "TEMPORARY_PROVIDER_FAILURE");
            log.warn("AI analysis {} failed temporarily on attempt {}", claim.analysisId(), claim.attemptCount());
            return;
        } catch (PermanentAnalysisFailureException exception) {
            metrics.recordError();
            persistence.fail(claim, "PERMANENT_PROVIDER_FAILURE");
            log.warn("AI analysis {} failed permanently", claim.analysisId());
            return;
        } finally {
            metrics.stopProviderCall(providerCall);
        }

        Set<String> activeCategoryCodes = Set.copyOf(request.activeCategoryCodes());
        try {
            recommendation = validator.validate(recommendation, activeCategoryCodes);
        } catch (InvalidAnalysisResponseException exception) {
            metrics.recordError();
            persistence.fail(claim, "INVALID_PROVIDER_RESPONSE");
            log.warn("AI analysis {} returned invalid structured output", claim.analysisId());
            return;
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(recommendation);
        } catch (RuntimeException exception) {
            metrics.recordError();
            persistence.fail(claim, "RECOMMENDATION_SERIALIZATION_FAILED");
            log.error("AI analysis {} could not serialize validated output", claim.analysisId());
            return;
        }
        if (persistence.complete(claim, json) == 0) {
            log.info("Discarded stale result for AI analysis {}", claim.analysisId());
        }
    }
}

