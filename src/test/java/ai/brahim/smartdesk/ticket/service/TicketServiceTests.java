package ai.brahim.smartdesk.ticket.service;

import ai.brahim.smartdesk.analysis.domain.AiAnalysisEntity;
import ai.brahim.smartdesk.analysis.repository.AiAnalysisRepository;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.service.TicketEventPublisher;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.domain.UserCredentials;
import ai.brahim.smartdesk.ticket.domain.CommentEntity;
import ai.brahim.smartdesk.ticket.domain.InvalidTicketOperationException;
import ai.brahim.smartdesk.ticket.domain.TicketEntity;
import ai.brahim.smartdesk.ticket.repository.CommentRepository;
import ai.brahim.smartdesk.ticket.repository.JdbcTicketManagementRepository;
import ai.brahim.smartdesk.ticket.repository.TicketHistoryRepository;
import ai.brahim.smartdesk.ticket.repository.TicketRepository;
import ai.brahim.smartdesk.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class TicketServiceTests {
    private TicketRepository tickets;
    private CommentRepository comments;
    private TicketHistoryRepository histories;
    private AiAnalysisRepository analyses;
    private UserRepository users;
    private JdbcTicketManagementRepository jdbc;
    private TicketAccessPolicy accessPolicy;
    private EntityManager entityManager;
    private TicketEventPublisher eventPublisher;
    private TicketService service;

    @BeforeEach
    void setUp() {
        tickets = mock(TicketRepository.class);
        comments = mock(CommentRepository.class);
        histories = mock(TicketHistoryRepository.class);
        analyses = mock(AiAnalysisRepository.class);
        users = mock(UserRepository.class);
        jdbc = mock(JdbcTicketManagementRepository.class);
        accessPolicy = new TicketAccessPolicy();
        entityManager = mock(EntityManager.class);
        eventPublisher = mock(TicketEventPublisher.class);
        service = new TicketService(tickets, comments, histories, analyses, users, jdbc, accessPolicy, entityManager,
                eventPublisher);
    }

    @Test
    void employeeTicketAndPendingAnalysisArePersistedInOneServiceTransaction() {
        when(users.existsByUserIdAndRoleAndActive(7L, "EMPLOYEE", "Y")).thenReturn(true);
        when(tickets.saveAndFlush(any(TicketEntity.class))).thenAnswer(invocation -> {
            TicketEntity ticket = invocation.getArgument(0);
            ReflectionTestUtils.setField(ticket, "ticketId", 41L);
            ReflectionTestUtils.setField(ticket, "status", "OPEN");
            ReflectionTestUtils.setField(ticket, "createdAt", OffsetDateTime.now());
            return ticket;
        });

        TicketService.TicketView view = service.create(employee(7), " Printer issue ", " Paper is jammed ");

        assertEquals(41L, view.ticketId());
        assertEquals(7L, view.ownerUserId());
        assertEquals("OPEN", view.status().name());
        var order = inOrder(tickets, analyses, entityManager);
        order.verify(tickets).saveAndFlush(any(TicketEntity.class));
        order.verify(analyses).saveAndFlush(any(AiAnalysisEntity.class));
        order.verify(entityManager).refresh(any(TicketEntity.class));
        org.mockito.ArgumentCaptor<TicketNotificationEvent> event =
                org.mockito.ArgumentCaptor.forClass(TicketNotificationEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(TicketNotificationEvent.Type.TICKET_CREATED, event.getValue().type());
        assertEquals(7L, event.getValue().ownerUserId());
    }

    @Test
    void employeesCannotReadAnotherEmployeesTicket() {
        TicketEntity ticket = ticket(30L, 8L, null, "OPEN", null, null);
        when(tickets.findById(30L)).thenReturn(Optional.of(ticket));

        TicketOperationException error = assertThrows(TicketOperationException.class,
                () -> service.findById(employee(7), 30L));

        assertEquals("TICKET_NOT_FOUND", error.getCode());
        verifyNoInteractions(comments, histories, jdbc);
    }

    @Test
    void technicianCannotReadTicketAssignedToSomeoneElse() {
        when(tickets.findById(30L)).thenReturn(Optional.of(ticket(30L, 8L, 12L, "ASSIGNED", 4L, "HIGH")));

        TicketOperationException error = assertThrows(TicketOperationException.class,
                () -> service.findById(technician(13), 30L));

        assertEquals("TICKET_NOT_FOUND", error.getCode());
    }

    @Test
    void assignedTechnicianStartsTicketThroughOraclePackageAndClearsJpaContext() {
        when(tickets.findById(30L)).thenReturn(Optional.of(ticket(30L, 8L, 12L, "ASSIGNED", 4L, "HIGH")));

        service.start(technician(12), 30L);

        verify(jdbc).start(org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.eq(12L),
                org.mockito.ArgumentMatchers.anyString());
        verify(entityManager).clear();
        org.mockito.ArgumentCaptor<TicketNotificationEvent> event =
                org.mockito.ArgumentCaptor.forClass(TicketNotificationEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(TicketNotificationEvent.Type.TICKET_STARTED, event.getValue().type());
        assertEquals(8L, event.getValue().ownerUserId());
    }

    @Test
    void invalidLifecycleOperationIsRejectedBeforeCallingOracle() {
        when(tickets.findById(30L)).thenReturn(Optional.of(ticket(30L, 8L, 12L, "CLOSED", 4L, "HIGH")));

        assertThrows(InvalidTicketOperationException.class, () -> service.start(technician(12), 30L));

        verify(jdbc, never()).start(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString());
        verify(entityManager, never()).clear();
    }

    @Test
    void closedTicketRejectsCommentBeforeDatabaseCall() {
        when(tickets.findById(30L)).thenReturn(Optional.of(ticket(30L, 8L, null, "CLOSED", 4L, "HIGH")));

        TicketOperationException error = assertThrows(TicketOperationException.class,
                () -> service.addComment(employee(8), 30L, "Cannot add after closure"));

        assertEquals("INVALID_TRANSITION", error.getCode());
        verify(jdbc, never()).addComment(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void authorizedCommentCreationUsesOracleLockingPackage() {
        CommentEntity comment = mock(CommentEntity.class);
        when(tickets.findById(30L)).thenReturn(Optional.of(ticket(30L, 8L, 12L, "IN_PROGRESS", 4L, "HIGH")));
        when(jdbc.addComment(30L, 12L, "Technician update")).thenReturn(54L);
        when(comments.findById(54L)).thenReturn(Optional.of(comment));

        service.addComment(technician(12), 30L, " Technician update ");

        verify(jdbc).addComment(30L, 12L, "Technician update");
        verify(entityManager).clear();
        verify(comments).findById(54L);
        org.mockito.ArgumentCaptor<TicketNotificationEvent> event =
                org.mockito.ArgumentCaptor.forClass(TicketNotificationEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(TicketNotificationEvent.Type.COMMENT_ADDED, event.getValue().type());
        assertEquals(12L, event.getValue().actorUserId());
    }

    private static SecurityUser employee(long userId) {
        return principal(userId, "EMPLOYEE");
    }

    private static SecurityUser technician(long userId) {
        return principal(userId, "TECHNICIAN");
    }

    private static SecurityUser principal(long userId, String role) {
        return new SecurityUser(new UserCredentials(userId, "user@example.test", "hash", role, true, false));
    }

    private static TicketEntity ticket(long id, long ownerId, Long technicianId, String status,
                                       Long categoryId, String priority) {
        TicketEntity ticket = new TicketEntityForTest();
        ReflectionTestUtils.setField(ticket, "ticketId", id);
        ReflectionTestUtils.setField(ticket, "ownerUserId", ownerId);
        ReflectionTestUtils.setField(ticket, "assignedTechnicianUserId", technicianId);
        ReflectionTestUtils.setField(ticket, "categoryId", categoryId);
        ReflectionTestUtils.setField(ticket, "title", "Test ticket");
        ReflectionTestUtils.setField(ticket, "description", "Test description");
        ReflectionTestUtils.setField(ticket, "priority", priority);
        ReflectionTestUtils.setField(ticket, "status", status);
        ReflectionTestUtils.setField(ticket, "solution", "Resolved solution" );
        return ticket;
    }

    private static class TicketEntityForTest extends TicketEntity {
        private TicketEntityForTest() { super(); }
    }
}
