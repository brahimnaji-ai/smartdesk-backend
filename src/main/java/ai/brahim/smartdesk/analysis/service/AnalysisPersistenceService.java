package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.AiAnalysisEntity;
import ai.brahim.smartdesk.analysis.repository.AiAnalysisRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "smartdesk.ai.enabled", havingValue = "true")
public class AnalysisPersistenceService {
    private final AiAnalysisRepository analysisRepository;
    private final int leaseSeconds;

    public AnalysisPersistenceService(AiAnalysisRepository analysisRepository,
                                     @Value("${smartdesk.ai.processing-lease-seconds:90}") int leaseSeconds,
                                     @Value("${smartdesk.ai.request-timeout-ms:60000}") int requestTimeoutMs) {
        this.analysisRepository = analysisRepository;
        this.leaseSeconds = leaseSeconds;
        if (requestTimeoutMs < 1000 || leaseSeconds * 1000L <= requestTimeoutMs) {
            throw new IllegalArgumentException("AI processing lease must exceed the configured request timeout");
        }
    }

    @Transactional
    public Optional<AnalysisClaim> claimNext() {
        String token = UUID.randomUUID().toString();
        if (analysisRepository.claimOldestPending(token, leaseSeconds) == 0) return Optional.empty();
        AiAnalysisEntity claimed = analysisRepository.findByProcessingToken(token)
                .orElseThrow(() -> new IllegalStateException("Claimed analysis could not be loaded"));
        return Optional.of(new AnalysisClaim(claimed.getAnalysisId(), claimed.getTicketId(),
                claimed.getAttemptCount(), token));
    }

    @Transactional
    public int complete(AnalysisClaim claim, String recommendationsJson) {
        return analysisRepository.completeIfCurrent(claim.analysisId(), claim.attemptCount(),
                claim.processingToken(), recommendationsJson);
    }

    @Transactional
    public int retryOrFail(AnalysisClaim claim, String safeErrorCode) {
        return analysisRepository.retryOrFailIfCurrent(claim.analysisId(), claim.attemptCount(),
                claim.processingToken(), safeErrorCode);
    }

    @Transactional
    public int fail(AnalysisClaim claim, String safeErrorCode) {
        return analysisRepository.failIfCurrent(claim.analysisId(), claim.attemptCount(),
                claim.processingToken(), safeErrorCode);
    }

    @Transactional
    public int recoverExpiredClaims() {
        return analysisRepository.recoverExpiredClaims();
    }
}
