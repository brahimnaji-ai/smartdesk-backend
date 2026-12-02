package ai.brahim.smartdesk.ticket.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "TICKETS", schema = "SMARTDESK_OWNER")
public class TicketEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TICKET_ID", nullable = false, precision = 19, updatable = false)
    private Long ticketId;

    @Column(name = "OWNER_USER_ID", nullable = false, precision = 19, updatable = false)
    private Long ownerUserId;

    @Column(name = "ASSIGNED_TECHNICIAN_USER_ID", precision = 19, insertable = false, updatable = false)
    private Long assignedTechnicianUserId;

    @Column(name = "CATEGORY_ID", precision = 19, insertable = false, updatable = false)
    private Long categoryId;

    @Column(name = "TITLE", nullable = false, length = 200, updatable = false)
    private String title;

    @Lob
    @Column(name = "DESCRIPTION", nullable = false, columnDefinition = "CLOB", updatable = false)
    private String description;

    @Column(name = "PRIORITY", length = 10, insertable = false, updatable = false)
    private String priority;

    @Column(name = "STATUS", nullable = false, length = 20, insertable = false, updatable = false)
    private String status;

    @Lob
    @Column(name = "SOLUTION", columnDefinition = "CLOB", insertable = false, updatable = false)
    private String solution;

    @Column(name = "CREATED_AT", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "RESOLVED_AT", insertable = false, updatable = false)
    private OffsetDateTime resolvedAt;

    @Column(name = "CLOSED_AT", insertable = false, updatable = false)
    private OffsetDateTime closedAt;

    protected TicketEntity() { }

    public static TicketEntity create(long ownerUserId, String title, String description) {
        TicketEntity ticket = new TicketEntity();
        ticket.ownerUserId = ownerUserId;
        ticket.title = title;
        ticket.description = description;
        return ticket;
    }

    public Long getTicketId() { return ticketId; }
    public Long getOwnerUserId() { return ownerUserId; }
    public Long getAssignedTechnicianUserId() { return assignedTechnicianUserId; }
    public Long getCategoryId() { return categoryId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getSolution() { return solution; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getResolvedAt() { return resolvedAt; }
    public OffsetDateTime getClosedAt() { return closedAt; }
}

