package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.AiAnalysisEntity;
import ai.brahim.smartdesk.analysis.repository.AiAnalysisRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnalysisPersistenceServiceTests {
    private final AiAnalysisRepository repository = mock(AiAnalysisRepository.class);

    @Test
    void claimRecordsLeaseTokenAndAttemptInTheDatabaseBeforeReturning() {
        AnalysisPersistenceService service = new AnalysisPersistenceService(repository, 90, 60000);
        AiAnalysisEntity row = mock(AiAnalysisEntity.class);
        when(repository.claimOldestPending(anyString(), eq(90))).thenReturn(1);
        when(repository.findByProcessingToken(anyString())).thenReturn(Optional.of(row));
        when(row.getAnalysisId()).thenReturn(7L);
        when(row.getTicketId()).thenReturn(42L);
        when(row.getAttemptCount()).thenReturn(2);

        AnalysisClaim claim = service.claimNext().orElseThrow();

        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(repository).claimOldestPending(token.capture(), eq(90));
        verify(repository).findByProcessingToken(token.getValue());
        assertEquals(7L, claim.analysisId());
        assertEquals(42L, claim.ticketId());
        assertEquals(2, claim.attemptCount());
        assertEquals(token.getValue(), claim.processingToken());
    }

    @Test
    void doesNotCreateAClaimWhenAnotherWorkerOwnsTheQueueHead() {
        AnalysisPersistenceService service = new AnalysisPersistenceService(repository, 90, 60000);
        when(repository.claimOldestPending(anyString(), eq(90))).thenReturn(0);

        assertEquals(Optional.empty(), service.claimNext());
    }

    @Test
    void processingLeaseMustOutlastProviderRequestTimeout() {
        assertThrows(IllegalArgumentException.class,
                () -> new AnalysisPersistenceService(repository, 60, 60000));
    }

    @Test
    void terminalWritesUseAttemptAndTokenAsCompareAndSetKeys() {
        AnalysisPersistenceService service = new AnalysisPersistenceService(repository, 90, 60000);
        AnalysisClaim claim = new AnalysisClaim(7, 42, 3, "token-123");

        service.complete(claim, "{\"summary\":\"ok\"}");

        verify(repository).completeIfCurrent(7, 3, "token-123", "{\"summary\":\"ok\"}");
    }
}
