package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.PermanentAnalysisFailureException;
import ai.brahim.smartdesk.analysis.domain.TemporaryAnalysisFailureException;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRecommendation;
import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRequest;
import ai.brahim.smartdesk.analysis.domain.TicketAnalyzer;
import ai.brahim.smartdesk.ticket.domain.TicketPriority;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketAnalysisFacadeTests {
    private final AnalysisPersistenceService persistence = mock(AnalysisPersistenceService.class);
    private final AnalysisRequestFactory requestFactory = mock(AnalysisRequestFactory.class);
    private final TicketAnalyzer analyzer = mock(TicketAnalyzer.class);
    private final ObjectMapper objectMapper = mock(ObjectMapper.class);
    private final TicketAnalysisRecommendationValidator validator = new TicketAnalysisRecommendationValidator();
    private final AiAnalysisMetrics metrics = new AiAnalysisMetrics(new SimpleMeterRegistry());
    private final TicketAnalysisFacade facade = new TicketAnalysisFacade(
            persistence, requestFactory, analyzer, validator, objectMapper, metrics);

    @Test
    void successfulRecommendationIsPersistedAsJsonOutsideAnyOracleTransaction() throws Exception {
        AnalysisClaim claim = claim();
        TicketAnalysisRequest request = request();
        TicketAnalysisRecommendation result = recommendation("HARDWARE");
        when(persistence.claimNext()).thenReturn(Optional.of(claim));
        when(requestFactory.forTicket(42)).thenReturn(request);
        when(analyzer.analyze(request)).thenAnswer(invocation -> {
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager
                    .isActualTransactionActive());
            return result;
        });
        when(objectMapper.writeValueAsString(any(TicketAnalysisRecommendation.class))).thenReturn("{\"suggestedCategoryCode\":\"HARDWARE\"}");

        facade.processNext();

        verify(persistence).complete(claim, "{\"suggestedCategoryCode\":\"HARDWARE\"}");
        verify(persistence, never()).fail(eq(claim), any());
        verify(persistence, never()).retryOrFail(eq(claim), any());
    }

    @Test
    void transientFailureRetriesThroughPersistentAttemptCounter() {
        AnalysisClaim claim = claim();
        when(persistence.claimNext()).thenReturn(Optional.of(claim));
        when(requestFactory.forTicket(42)).thenReturn(request());
        when(analyzer.analyze(any())).thenThrow(new TemporaryAnalysisFailureException("temporary", new RuntimeException()));

        facade.processNext();

        verify(persistence).retryOrFail(claim, "TEMPORARY_PROVIDER_FAILURE");
        verify(persistence, never()).complete(eq(claim), any());
    }

    @Test
    void permanentProviderFailureMarksAnalysisFailed() {
        AnalysisClaim claim = claim();
        when(persistence.claimNext()).thenReturn(Optional.of(claim));
        when(requestFactory.forTicket(42)).thenReturn(request());
        when(analyzer.analyze(any())).thenThrow(new PermanentAnalysisFailureException("rejected", new RuntimeException()));

        facade.processNext();

        verify(persistence).fail(claim, "PERMANENT_PROVIDER_FAILURE");
        verify(persistence, never()).retryOrFail(eq(claim), any());
    }

    @Test
    void invalidUntrustedOutputIsRejectedWithoutChangingOfficialTicketFields() {
        AnalysisClaim claim = claim();
        when(persistence.claimNext()).thenReturn(Optional.of(claim));
        when(requestFactory.forTicket(42)).thenReturn(request());
        when(analyzer.analyze(any())).thenReturn(recommendation("INACTIVE_CATEGORY"));

        facade.processNext();

        verify(persistence).fail(claim, "INVALID_PROVIDER_RESPONSE");
        verify(persistence, never()).complete(eq(claim), any());
    }

    @Test
    void noClaimDoesNotInvokeProvider() {
        when(persistence.claimNext()).thenReturn(Optional.empty());

        facade.processNext();

        verify(analyzer, never()).analyze(any());
    }

    private static AnalysisClaim claim() { return new AnalysisClaim(1, 42, 1, "claim-token"); }

    private static TicketAnalysisRequest request() {
        return new TicketAnalysisRequest("instructions", "ticket context", List.of("HARDWARE", "SOFTWARE"));
    }

    private static TicketAnalysisRecommendation recommendation(String category) {
        return new TicketAnalysisRecommendation(category, TicketPriority.MEDIUM, "Check the device.",
                List.of("Check the power cable"), 0.8);
    }
}

