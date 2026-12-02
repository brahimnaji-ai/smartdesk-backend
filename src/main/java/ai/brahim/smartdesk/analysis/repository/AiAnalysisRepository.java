package ai.brahim.smartdesk.analysis.repository;

import ai.brahim.smartdesk.analysis.domain.AiAnalysisEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AiAnalysisRepository extends JpaRepository<AiAnalysisEntity, Long> {
    Optional<AiAnalysisEntity> findByProcessingToken(String processingToken);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE SMARTDESK_OWNER.AI_ANALYSES
               SET STATUS = 'PROCESSING',
                   ATTEMPT_COUNT = ATTEMPT_COUNT + 1,
                   PROCESSING_STARTED_AT = SYSTIMESTAMP,
                   LEASE_EXPIRES_AT = SYSTIMESTAMP + NUMTODSINTERVAL(:leaseSeconds, 'SECOND'),
                   PROCESSING_TOKEN = :token,
                   ERROR_DETAIL = NULL
             WHERE ANALYSIS_ID = (
                   SELECT MIN(ANALYSIS_ID) FROM SMARTDESK_OWNER.AI_ANALYSES
                    WHERE STATUS = 'PENDING' AND ATTEMPT_COUNT < 3
             )
               AND STATUS = 'PENDING'
               AND ATTEMPT_COUNT < 3
            """, nativeQuery = true)
    int claimOldestPending(@Param("token") String token, @Param("leaseSeconds") int leaseSeconds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE SMARTDESK_OWNER.AI_ANALYSES
               SET STATUS = 'COMPLETED',
                   COMPLETED_AT = SYSTIMESTAMP,
                   PROCESSING_STARTED_AT = NULL,
                   LEASE_EXPIRES_AT = NULL,
                   PROCESSING_TOKEN = NULL,
                   RECOMMENDATIONS_JSON = :recommendationsJson,
                   ERROR_DETAIL = NULL
             WHERE ANALYSIS_ID = :analysisId
               AND STATUS = 'PROCESSING'
               AND ATTEMPT_COUNT = :attemptCount
               AND PROCESSING_TOKEN = :token
            """, nativeQuery = true)
    int completeIfCurrent(@Param("analysisId") long analysisId, @Param("attemptCount") int attemptCount,
                          @Param("token") String token, @Param("recommendationsJson") String recommendationsJson);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE SMARTDESK_OWNER.AI_ANALYSES
               SET STATUS = CASE WHEN ATTEMPT_COUNT < 3 THEN 'PENDING' ELSE 'FAILED' END,
                   COMPLETED_AT = CASE WHEN ATTEMPT_COUNT < 3 THEN NULL ELSE SYSTIMESTAMP END,
                   PROCESSING_STARTED_AT = NULL,
                   LEASE_EXPIRES_AT = NULL,
                   PROCESSING_TOKEN = NULL,
                   ERROR_DETAIL = :errorDetail
             WHERE ANALYSIS_ID = :analysisId
               AND STATUS = 'PROCESSING'
               AND ATTEMPT_COUNT = :attemptCount
               AND PROCESSING_TOKEN = :token
            """, nativeQuery = true)
    int retryOrFailIfCurrent(@Param("analysisId") long analysisId, @Param("attemptCount") int attemptCount,
                             @Param("token") String token, @Param("errorDetail") String errorDetail);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE SMARTDESK_OWNER.AI_ANALYSES
               SET STATUS = 'FAILED',
                   COMPLETED_AT = SYSTIMESTAMP,
                   PROCESSING_STARTED_AT = NULL,
                   LEASE_EXPIRES_AT = NULL,
                   PROCESSING_TOKEN = NULL,
                   ERROR_DETAIL = :errorDetail
             WHERE ANALYSIS_ID = :analysisId
               AND STATUS = 'PROCESSING'
               AND ATTEMPT_COUNT = :attemptCount
               AND PROCESSING_TOKEN = :token
            """, nativeQuery = true)
    int failIfCurrent(@Param("analysisId") long analysisId, @Param("attemptCount") int attemptCount,
                      @Param("token") String token, @Param("errorDetail") String errorDetail);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE SMARTDESK_OWNER.AI_ANALYSES
               SET STATUS = CASE WHEN ATTEMPT_COUNT < 3 THEN 'PENDING' ELSE 'FAILED' END,
                   COMPLETED_AT = CASE WHEN ATTEMPT_COUNT < 3 THEN NULL ELSE SYSTIMESTAMP END,
                   PROCESSING_STARTED_AT = NULL,
                   LEASE_EXPIRES_AT = NULL,
                   PROCESSING_TOKEN = NULL,
                   ERROR_DETAIL = 'Processing lease expired before completion'
             WHERE STATUS = 'PROCESSING'
               AND LEASE_EXPIRES_AT <= SYSTIMESTAMP
            """, nativeQuery = true)
    int recoverExpiredClaims();
}
