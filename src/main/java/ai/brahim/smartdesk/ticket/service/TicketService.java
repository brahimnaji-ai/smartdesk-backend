package ai.brahim.smartdesk.ticket.service;

import ai.brahim.smartdesk.analysis.domain.AiAnalysisEntity;
import ai.brahim.smartdesk.analysis.repository.AiAnalysisRepository;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.service.TicketEventPublisher;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.ticket.domain.CommentEntity;
import ai.brahim.smartdesk.ticket.domain.Ticket;
import ai.brahim.smartdesk.ticket.domain.TicketAssignment;
import ai.brahim.smartdesk.ticket.domain.TicketEntity;
import ai.brahim.smartdesk.ticket.domain.TicketHistoryEntity;
import ai.brahim.smartdesk.ticket.domain.TicketPriority;
import ai.brahim.smartdesk.ticket.domain.TicketResolution;
import ai.brahim.smartdesk.ticket.domain.TicketStatus;
import ai.brahim.smartdesk.ticket.domain.ResolutionRejection;
import ai.brahim.smartdesk.ticket.repository.CommentRepository;
import ai.brahim.smartdesk.ticket.repository.JdbcTicketManagementRepository;
import ai.brahim.smartdesk.ticket.repository.TicketHistoryRepository;
import ai.brahim.smartdesk.ticket.repository.TicketRepository;
import ai.brahim.smartdesk.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class TicketService {
    private static final int MAX_PAGE_SIZE = 100;

    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final TicketHistoryRepository historyRepository;
    private final AiAnalysisRepository analysisRepository;
    private final UserRepository userRepository;
    private final JdbcTicketManagementRepository jdbcTicketManagementRepository;
    private final TicketAccessPolicy accessPolicy;
    private final EntityManager entityManager;
    private final TicketEventPublisher eventPublisher;

    public TicketService(TicketRepository ticketRepository,
                         CommentRepository commentRepository,
                         TicketHistoryRepository historyRepository,
                         AiAnalysisRepository analysisRepository,
                         UserRepository userRepository,
                         JdbcTicketManagementRepository jdbcTicketManagementRepository,
                         TicketAccessPolicy accessPolicy,
                         EntityManager entityManager,
                         TicketEventPublisher eventPublisher) {
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.historyRepository = historyRepository;
        this.analysisRepository = analysisRepository;
        this.userRepository = userRepository;
        this.jdbcTicketManagementRepository = jdbcTicketManagementRepository;
        this.accessPolicy = accessPolicy;
        this.entityManager = entityManager;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TicketView create(SecurityUser actor, String title, String description) {
        accessPolicy.requireRole(actor, "EMPLOYEE");
        if (!userRepository.existsByUserIdAndRoleAndActive(actor.userId(), "EMPLOYEE", "Y")) {
            throw forbidden();
        }

        TicketEntity ticket = ticketRepository.saveAndFlush(
                TicketEntity.create(actor.userId(), title.trim(), description.trim()));
        analysisRepository.saveAndFlush(AiAnalysisEntity.pendingForTicket(ticket.getTicketId()));
        publishNotification(ticket, newAuditContextId(), TicketNotificationEvent.Type.TICKET_CREATED,
                actor.userId(), null, null);
        entityManager.refresh(ticket);
        return TicketView.from(ticket);
    }

    @Transactional(readOnly = true)
    public Page<TicketView> search(SecurityUser actor, TicketSearch search, Pageable pageable) {
        Long ownerId = null;
        Long technicianId = null;
        switch (actor.role()) {
            case "EMPLOYEE" -> ownerId = actor.userId();
            case "TECHNICIAN" -> technicianId = actor.userId();
            case "ADMIN" -> { }
            default -> throw forbidden();
        }

        Pageable bounded = pageable.getPageSize() > MAX_PAGE_SIZE
                ? PageRequest.of(pageable.getPageNumber(), MAX_PAGE_SIZE, pageable.getSort()) : pageable;
        return ticketRepository.searchVisible(ownerId, technicianId, value(search.status()), value(search.priority()),
                        search.categoryId(), search.createdAfter(), search.createdBefore(), normalizeQuery(search.title()), bounded)
                .map(TicketView::from);
    }

    @Transactional(readOnly = true)
    public TicketView findById(SecurityUser actor, long ticketId) {
        return TicketView.from(visibleTicket(actor, ticketId));
    }

    @Transactional(readOnly = true)
    public List<CommentView> listComments(SecurityUser actor, long ticketId) {
        visibleTicket(actor, ticketId);
        return commentRepository.findByTicketIdOrderByCreatedAtAscCommentIdAsc(ticketId)
                .stream().map(CommentView::from).toList();
    }

    @Transactional
    public CommentView addComment(SecurityUser actor, long ticketId, String content) {
        TicketEntity ticket = visibleTicket(actor, ticketId);
        if (TicketStatus.CLOSED.name().equals(ticket.getStatus())) {
            throw new TicketOperationException("INVALID_TRANSITION", "Closed tickets do not accept comments", HttpStatus.CONFLICT);
        }
        String eventId = newAuditContextId();
        long commentId = jdbcTicketManagementRepository.addComment(ticketId, actor.userId(), content.trim());
        entityManager.clear();
        CommentView created = commentRepository.findById(commentId).map(CommentView::from)
                .orElseThrow(() -> new TicketOperationException("COMMENT_NOT_FOUND",
                        "Created comment could not be read", HttpStatus.INTERNAL_SERVER_ERROR));
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.COMMENT_ADDED, actor.userId(),
                ticket.getAssignedTechnicianUserId(), null);
        return created;
    }

    @Transactional(readOnly = true)
    public List<HistoryView> history(SecurityUser actor, long ticketId) {
        visibleTicket(actor, ticketId);
        return historyRepository.findByTicketIdOrderByOccurredAtAscHistoryIdAsc(ticketId)
                .stream().map(HistoryView::from).toList();
    }

    @Transactional
    public void classify(SecurityUser actor, long ticketId, long categoryId, TicketPriority priority) {
        accessPolicy.requireRole(actor, "ADMIN");
        TicketEntity ticket = requireTicket(ticketId);
        requireState(ticket, TicketStatus.OPEN);
        jdbcTicketManagementRepository.classify(ticketId, actor.userId(), categoryId, priority.name(), newAuditContextId());
        entityManager.clear();
    }

    @Transactional
    public void assign(SecurityUser actor, long ticketId, long technicianId, long categoryId, TicketPriority priority) {
        accessPolicy.requireRole(actor, "ADMIN");
        TicketEntity ticket = visibleTicket(actor, ticketId);
        ticket(ticket).lifecycleState().assign(new TicketAssignment(technicianId, categoryId, priority, null));
        String eventId = newAuditContextId();
        jdbcTicketManagementRepository.assign(ticketId, actor.userId(), technicianId, categoryId,
                priority.name(), eventId);
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.TICKET_ASSIGNED,
                actor.userId(), technicianId, null);
        entityManager.clear();
    }

    @Transactional
    public void reassign(SecurityUser actor, long ticketId, long technicianId, String reason) {
        accessPolicy.requireRole(actor, "ADMIN");
        TicketEntity ticket = visibleTicket(actor, ticketId);
        Ticket snapshot = ticket(ticket);
        if (snapshot.status() != TicketStatus.ASSIGNED && snapshot.status() != TicketStatus.IN_PROGRESS) {
            throw new TicketOperationException("INVALID_TRANSITION", "Only assigned or in-progress tickets can be reassigned",
                    HttpStatus.CONFLICT);
        }
        if (ticket.getAssignedTechnicianUserId().equals(technicianId)) {
            throw new TicketOperationException("SAME_TECHNICIAN", "Choose a different technician", HttpStatus.CONFLICT);
        }
        snapshot.lifecycleState().reassign(new TicketAssignment(technicianId,
                ticket.getCategoryId(), TicketPriority.valueOf(ticket.getPriority()), reason));
        Long previousTechnicianId = ticket.getAssignedTechnicianUserId();
        String eventId = newAuditContextId();
        jdbcTicketManagementRepository.reassign(ticketId, actor.userId(), technicianId, reason.trim(), eventId);
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.TICKET_REASSIGNED, actor.userId(),
                technicianId, previousTechnicianId);
        entityManager.clear();
    }

    @Transactional
    public void start(SecurityUser actor, long ticketId) {
        accessPolicy.requireRole(actor, "TECHNICIAN");
        TicketEntity ticket = visibleTicket(actor, ticketId);
        ticket(ticket).lifecycleState().start();
        String eventId = newAuditContextId();
        jdbcTicketManagementRepository.start(ticketId, actor.userId(), eventId);
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.TICKET_STARTED, actor.userId(),
                ticket.getAssignedTechnicianUserId(), null);
        entityManager.clear();
    }

    @Transactional
    public void resolve(SecurityUser actor, long ticketId, String solution) {
        accessPolicy.requireRole(actor, "TECHNICIAN");
        TicketEntity ticket = visibleTicket(actor, ticketId);
        ticket(ticket).lifecycleState().resolve(new TicketResolution(solution));
        String eventId = newAuditContextId();
        jdbcTicketManagementRepository.resolve(ticketId, actor.userId(), solution.trim(), eventId);
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.TICKET_RESOLVED, actor.userId(),
                ticket.getAssignedTechnicianUserId(), null);
        entityManager.clear();
    }

    @Transactional
    public void rejectResolution(SecurityUser actor, long ticketId, String reason) {
        accessPolicy.requireRole(actor, "EMPLOYEE");
        TicketEntity ticket = visibleTicket(actor, ticketId);
        ticket(ticket).lifecycleState().rejectResolution(new ResolutionRejection(reason));
        String eventId = newAuditContextId();
        jdbcTicketManagementRepository.reject(ticketId, actor.userId(), reason.trim(), eventId);
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.TICKET_REJECTED, actor.userId(),
                ticket.getAssignedTechnicianUserId(), null);
        entityManager.clear();
    }

    @Transactional
    public void acceptResolution(SecurityUser actor, long ticketId) {
        accessPolicy.requireRole(actor, "EMPLOYEE");
        TicketEntity ticket = visibleTicket(actor, ticketId);
        ticket(ticket).lifecycleState().acceptResolution();
        String eventId = newAuditContextId();
        jdbcTicketManagementRepository.accept(ticketId, actor.userId(), eventId);
        publishNotification(ticket, eventId, TicketNotificationEvent.Type.TICKET_MANUALLY_CLOSED, actor.userId(),
                ticket.getAssignedTechnicianUserId(), null);
        entityManager.clear();
    }

    private void publishNotification(TicketEntity ticket, String eventId, TicketNotificationEvent.Type type,
                                     Long actorUserId, Long assignedTechnicianUserId,
                                     Long previousTechnicianUserId) {
        eventPublisher.publish(new TicketNotificationEvent(ticket.getTicketId(), eventId, type,
                ticket.getOwnerUserId(), assignedTechnicianUserId, previousTechnicianUserId, actorUserId));
    }

    private TicketEntity visibleTicket(SecurityUser actor, long ticketId) {
        TicketEntity ticket = requireTicket(ticketId);
        accessPolicy.requireVisible(ticket, actor);
        return ticket;
    }

    private TicketEntity requireTicket(long ticketId) {
        return ticketRepository.findById(ticketId).orElseThrow(() -> new TicketOperationException(
                "TICKET_NOT_FOUND", "Ticket not found", HttpStatus.NOT_FOUND));
    }

    private static void requireState(TicketEntity ticket, TicketStatus requiredStatus) {
        if (!requiredStatus.name().equals(ticket.getStatus())) {
            throw new TicketOperationException("INVALID_TRANSITION", "Operation is not allowed for the current ticket state",
                    HttpStatus.CONFLICT);
        }
    }

    private static Ticket ticket(TicketEntity entity) {
        return new Ticket(entity.getTicketId(), entity.getOwnerUserId(),
                entity.getAssignedTechnicianUserId(), entity.getCategoryId(), entity.getTitle(), entity.getDescription(),
                entity.getPriority() == null ? null : TicketPriority.valueOf(entity.getPriority()),
                TicketStatus.valueOf(entity.getStatus()), entity.getSolution());
    }

    private static String value(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static String normalizeQuery(String query) {
        return query == null || query.isBlank() ? null : query.trim();
    }

    private static String newAuditContextId() {
        return UUID.randomUUID().toString();
    }

    private static TicketOperationException forbidden() {
        return new TicketOperationException("ACTOR_NOT_AUTHORIZED", "You are not authorized for this operation",
                HttpStatus.FORBIDDEN);
    }

    public record TicketSearch(TicketStatus status, TicketPriority priority, Long categoryId,
                               OffsetDateTime createdAfter, OffsetDateTime createdBefore, String title) {
        public TicketSearch {
            if (categoryId != null && categoryId <= 0) throw new IllegalArgumentException("categoryId must be positive");
            if (createdAfter != null && createdBefore != null && !createdAfter.isBefore(createdBefore)) {
                throw new TicketOperationException("INVALID_REQUEST", "createdAfter must be before createdBefore",
                        HttpStatus.BAD_REQUEST);
            }
        }
    }

    public record TicketView(Long ticketId, Long ownerUserId, Long assignedTechnicianUserId, Long categoryId,
                             String title, String description, TicketPriority priority, TicketStatus status,
                             String solution, OffsetDateTime createdAt, OffsetDateTime resolvedAt, OffsetDateTime closedAt) {
        static TicketView from(TicketEntity ticket) {
            return new TicketView(ticket.getTicketId(), ticket.getOwnerUserId(), ticket.getAssignedTechnicianUserId(),
                    ticket.getCategoryId(), ticket.getTitle(), ticket.getDescription(),
                    ticket.getPriority() == null ? null : TicketPriority.valueOf(ticket.getPriority()),
                    ticket.getStatus() == null ? TicketStatus.OPEN : TicketStatus.valueOf(ticket.getStatus()),
                    ticket.getSolution(), ticket.getCreatedAt(), ticket.getResolvedAt(), ticket.getClosedAt());
        }
    }

    public record CommentView(Long commentId, Long ticketId, Long authorUserId, String content,
                              OffsetDateTime createdAt) {
        static CommentView from(CommentEntity comment) {
            return new CommentView(comment.getCommentId(), comment.getTicketId(), comment.getAuthorUserId(),
                    comment.getContent(), comment.getCreatedAt());
        }
    }

    public record HistoryView(Long historyId, String eventType, String origin, Long actorUserId,
                              String previousStatus, String newStatus, Long previousTechnicianUserId,
                              Long newTechnicianUserId, String reason, OffsetDateTime occurredAt) {
        static HistoryView from(TicketHistoryEntity entry) {
            return new HistoryView(entry.getHistoryId(), entry.getEventType(), entry.getOrigin(), entry.getActorUserId(),
                    entry.getPreviousStatus(), entry.getNewStatus(), entry.getPreviousTechnicianUserId(),
                    entry.getNewTechnicianUserId(), entry.getReason(), entry.getOccurredAt());
        }
    }
}
