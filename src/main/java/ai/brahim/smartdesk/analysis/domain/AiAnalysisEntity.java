package ai.brahim.smartdesk.analysis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "AI_ANALYSES", schema = "SMARTDESK_OWNER")
public class AiAnalysisEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ANALYSIS_ID", nullable = false, precision = 19, updatable = false)
    private Long analysisId;

    @Column(name = "TICKET_ID", nullable = false, precision = 19, updatable = false)
    private Long ticketId;

    @Column(name = "STATUS", nullable = false, length = 12, updatable = false)
    private String status;

    @Column(name = "ATTEMPT_COUNT", nullable = false, precision = 1, insertable = false, updatable = false)
    private Integer attemptCount;

    @Column(name = "CREATED_AT", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "PROCESSING_STARTED_AT", insertable = false, updatable = false)
    private OffsetDateTime processingStartedAt;

    @Column(name = "LEASE_EXPIRES_AT", insertable = false, updatable = false)
    private OffsetDateTime leaseExpiresAt;

    @Column(name = "COMPLETED_AT", insertable = false, updatable = false)
    private OffsetDateTime completedAt;

    @Column(name = "PROCESSING_TOKEN", length = 36, insertable = false, updatable = false)
    private String processingToken;

    @Lob
    @Column(name = "RECOMMENDATIONS_JSON", columnDefinition = "CLOB", insertable = false, updatable = false)
    private String recommendationsJson;

    @Lob
    @Column(name = "ERROR_DETAIL", columnDefinition = "CLOB", insertable = false, updatable = false)
    private String errorDetail;

    protected AiAnalysisEntity() { }

    public static AiAnalysisEntity pendingForTicket(long ticketId) {
        AiAnalysisEntity analysis = new AiAnalysisEntity();
        analysis.ticketId = ticketId;
        analysis.status = "PENDING";
        return analysis;
    }

    public Long getAnalysisId() { return analysisId; }
    public Long getTicketId() { return ticketId; }
    public String getStatus() { return status; }
    public Integer getAttemptCount() { return attemptCount; }
    public String getProcessingToken() { return processingToken; }
    public String getRecommendationsJson() { return recommendationsJson; }
    public String getErrorDetail() { return errorDetail; }
}

