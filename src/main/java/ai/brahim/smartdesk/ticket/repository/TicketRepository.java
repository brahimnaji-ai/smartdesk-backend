package ai.brahim.smartdesk.ticket.repository;

import ai.brahim.smartdesk.ticket.domain.TicketEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;

public interface TicketRepository extends JpaRepository<TicketEntity, Long> {
    @Query(value = """
            select t from TicketEntity t
            where (:ownerId is null or t.ownerUserId = :ownerId)
              and (:technicianId is null or t.assignedTechnicianUserId = :technicianId)
              and (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
              and (:categoryId is null or t.categoryId = :categoryId)
              and (:createdAfter is null or t.createdAt >= :createdAfter)
              and (:createdBefore is null or t.createdAt < :createdBefore)
              and (:titleQuery is null or lower(t.title) like concat(concat('%', lower(:titleQuery)), '%'))
            """,
            countQuery = """
            select count(t) from TicketEntity t
            where (:ownerId is null or t.ownerUserId = :ownerId)
              and (:technicianId is null or t.assignedTechnicianUserId = :technicianId)
              and (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
              and (:categoryId is null or t.categoryId = :categoryId)
              and (:createdAfter is null or t.createdAt >= :createdAfter)
              and (:createdBefore is null or t.createdAt < :createdBefore)
              and (:titleQuery is null or lower(t.title) like concat(concat('%', lower(:titleQuery)), '%'))
            """)
    Page<TicketEntity> searchVisible(@Param("ownerId") Long ownerId,
                                     @Param("technicianId") Long technicianId,
                                     @Param("status") String status,
                                     @Param("priority") String priority,
                                     @Param("categoryId") Long categoryId,
                                     @Param("createdAfter") OffsetDateTime createdAfter,
                                     @Param("createdBefore") OffsetDateTime createdBefore,
                                     @Param("titleQuery") String titleQuery,
                                     Pageable pageable);
}
