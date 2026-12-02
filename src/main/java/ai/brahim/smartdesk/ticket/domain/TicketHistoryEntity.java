package ai.brahim.smartdesk.ticket.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "TICKET_HISTORY", schema = "SMARTDESK_OWNER")
public class TicketHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "HISTORY_ID", nullable = false, precision = 19, updatable = false)
    private Long historyId;

    @Column(name = "TICKET_ID", nullable = false, precision = 19, insertable = false, updatable = false)
    private Long ticketId;

    @Column(name = "EVENT_TYPE", nullable = false, length = 32, insertable = false, updatable = false)
    private String eventType;

    @Column(name = "ORIGIN", nullable = false, length = 8, insertable = false, updatable = false)
    private String origin;

    @Column(name = "ACTOR_USER_ID", precision = 19, insertable = false, updatable = false)
    private Long actorUserId;

    @Column(name = "PREVIOUS_STATUS", length = 20, insertable = false, updatable = false)
    private String previousStatus;

    @Column(name = "NEW_STATUS", length = 20, insertable = false, updatable = false)
    private String newStatus;

    @Column(name = "PREVIOUS_TECHNICIAN_USER_ID", precision = 19, insertable = false, updatable = false)
    private Long previousTechnicianUserId;

    @Column(name = "NEW_TECHNICIAN_USER_ID", precision = 19, insertable = false, updatable = false)
    private Long newTechnicianUserId;

    @Column(name = "REASON", length = 1000, insertable = false, updatable = false)
    private String reason;

    @Column(name = "OCCURRED_AT", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime occurredAt;

    @Column(name = "AUDIT_CONTEXT_ID", length = 36, insertable = false, updatable = false)
    private String auditContextId;

    protected TicketHistoryEntity() { }

    public Long getHistoryId() { return historyId; }
    public Long getTicketId() { return ticketId; }
    public String getEventType() { return eventType; }
    public String getOrigin() { return origin; }
    public Long getActorUserId() { return actorUserId; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public Long getPreviousTechnicianUserId() { return previousTechnicianUserId; }
    public Long getNewTechnicianUserId() { return newTechnicianUserId; }
    public String getReason() { return reason; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
}

