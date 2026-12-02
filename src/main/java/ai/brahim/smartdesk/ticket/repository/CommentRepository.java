package ai.brahim.smartdesk.ticket.repository;

import ai.brahim.smartdesk.ticket.domain.CommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
    List<CommentEntity> findByTicketIdOrderByCreatedAtAscCommentIdAsc(Long ticketId);
}
