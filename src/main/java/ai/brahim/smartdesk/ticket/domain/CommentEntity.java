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
@Table(name = "COMMENTS", schema = "SMARTDESK_OWNER")
public class CommentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "COMMENT_ID", nullable = false, precision = 19, updatable = false)
    private Long commentId;

    @Column(name = "TICKET_ID", nullable = false, precision = 19, updatable = false)
    private Long ticketId;

    @Column(name = "AUTHOR_USER_ID", nullable = false, precision = 19, updatable = false)
    private Long authorUserId;

    @Lob
    @Column(name = "CONTENT", nullable = false, columnDefinition = "CLOB", updatable = false)
    private String content;

    @Column(name = "CREATED_AT", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected CommentEntity() { }

    public Long getCommentId() { return commentId; }
    public Long getTicketId() { return ticketId; }
    public Long getAuthorUserId() { return authorUserId; }
    public String getContent() { return content; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}

