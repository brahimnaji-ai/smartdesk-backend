package ai.brahim.smartdesk.ticket.domain;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketDomainModelTests {
    @Test
    void openTicketHasNoTechnicianAndLaterStatesRequireOne() {
        Ticket open = new Ticket(null, 8, null, null, "Laptop issue", "Device does not start.", null, TicketStatus.OPEN, null);
        assertEquals(TicketStatus.OPEN, open.status());
        assertNull(open.assignedTechnicianUserId());

        assertThrows(IllegalArgumentException.class, () -> new Ticket(null, 8, null, 4L,
                "Laptop issue", "Device does not start.", TicketPriority.MEDIUM, TicketStatus.ASSIGNED, null));
        assertThrows(IllegalArgumentException.class, () -> new Ticket(null, 8, 12L, 4L,
                "Laptop issue", "Device does not start.", TicketPriority.MEDIUM, TicketStatus.RESOLVED, null));
    }

    @Test
    void ticketPreservesOwnerAndResolvedSolutionInSnapshot() {
        Ticket ticket = new Ticket(21L, 8, 12L, 4L, "Laptop issue", "Device does not start.",
                TicketPriority.MEDIUM, TicketStatus.RESOLVED, "Replaced the power adapter.");
        assertEquals(8, ticket.ownerUserId());
        assertEquals(12L, ticket.assignedTechnicianUserId());
        assertEquals("Replaced the power adapter.", ticket.solution());
    }

    @Test
    void ticketDelegatesLifecycleBehaviorToItsCurrentState() {
        Ticket ticket = new Ticket(21L, 8, null, null, "Laptop issue", "Device does not start.",
                null, TicketStatus.OPEN, null);
        assertEquals(TicketStatus.ASSIGNED, ticket.lifecycleState().assign(
                new TicketAssignment(12, 4, TicketPriority.MEDIUM, null)));
    }

    @Test
    void commentAndHistoryContractsAreImmutableRecords() {
        TicketComment comment = new TicketComment(21, 8, "I can confirm it works now.", OffsetDateTime.now());
        TicketHistoryEntry history = new TicketHistoryEntry(21, "RESOLUTION_REJECTED", TicketStatus.RESOLVED,
                TicketStatus.IN_PROGRESS, 8L, "The issue still occurs.", OffsetDateTime.now());
        assertEquals("I can confirm it works now.", comment.content());
        assertEquals(TicketStatus.IN_PROGRESS, history.newStatus());
        assertThrows(IllegalArgumentException.class, () -> new TicketComment(21, 8, " ", OffsetDateTime.now()));
    }
}
