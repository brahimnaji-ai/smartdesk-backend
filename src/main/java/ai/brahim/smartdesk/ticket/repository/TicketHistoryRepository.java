package ai.brahim.smartdesk.ticket.repository;

import ai.brahim.smartdesk.ticket.domain.TicketHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketHistoryRepository extends JpaRepository<TicketHistoryEntity, Long> {
    List<TicketHistoryEntity> findByTicketIdOrderByOccurredAtAscHistoryIdAsc(Long ticketId);
}
