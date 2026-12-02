package ai.brahim.smartdesk.ticket.domain;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketStateTests {
    private static final TicketAssignment ASSIGNMENT = new TicketAssignment(12, 4, TicketPriority.HIGH, null);
    private static final TicketAssignment REASSIGNMENT = new TicketAssignment(13, 4, TicketPriority.HIGH, "Coverage change");
    private static final TicketResolution RESOLUTION = new TicketResolution("Reinstalled the driver and verified printing.");
    private static final ResolutionRejection REJECTION = new ResolutionRejection("The issue still occurs.");

    @Test
    void statePatternHasOneExplicitImplementationForEveryStatus() {
        assertInstanceOf(OpenTicketState.class, TicketStates.forStatus(TicketStatus.OPEN));
        assertInstanceOf(AssignedTicketState.class, TicketStates.forStatus(TicketStatus.ASSIGNED));
        assertInstanceOf(InProgressTicketState.class, TicketStates.forStatus(TicketStatus.IN_PROGRESS));
        assertInstanceOf(ResolvedTicketState.class, TicketStates.forStatus(TicketStatus.RESOLVED));
        assertInstanceOf(ClosedTicketState.class, TicketStates.forStatus(TicketStatus.CLOSED));
    }

    @Test
    void allowedTransitionsMatchTheFrozenLifecycle() {
        Map<TicketStatus, Map<TicketOperation, TicketStatus>> transitions = new EnumMap<>(TicketStatus.class);
        transitions.put(TicketStatus.OPEN, Map.of(TicketOperation.ASSIGN, TicketStatus.ASSIGNED));
        transitions.put(TicketStatus.ASSIGNED, Map.of(
                TicketOperation.REASSIGN, TicketStatus.ASSIGNED,
                TicketOperation.START, TicketStatus.IN_PROGRESS));
        transitions.put(TicketStatus.IN_PROGRESS, Map.of(
                TicketOperation.REASSIGN, TicketStatus.ASSIGNED,
                TicketOperation.RESOLVE, TicketStatus.RESOLVED));
        transitions.put(TicketStatus.RESOLVED, Map.of(
                TicketOperation.ACCEPT_RESOLUTION, TicketStatus.CLOSED,
                TicketOperation.REJECT_RESOLUTION, TicketStatus.IN_PROGRESS,
                TicketOperation.AUTOMATIC_CLOSE, TicketStatus.CLOSED));
        transitions.put(TicketStatus.CLOSED, Map.of());

        Map<TicketOperation, Function<TicketState, TicketStatus>> operations = Map.of(
                TicketOperation.ASSIGN, state -> state.assign(ASSIGNMENT),
                TicketOperation.REASSIGN, state -> state.reassign(REASSIGNMENT),
                TicketOperation.START, TicketState::start,
                TicketOperation.RESOLVE, state -> state.resolve(RESOLUTION),
                TicketOperation.ACCEPT_RESOLUTION, TicketState::acceptResolution,
                TicketOperation.REJECT_RESOLUTION, state -> state.rejectResolution(REJECTION),
                TicketOperation.AUTOMATIC_CLOSE, TicketState::automaticallyClose);

        for (TicketStatus status : TicketStatus.values()) {
            TicketState state = TicketStates.forStatus(status);
            assertEquals(status, state.status());
            for (TicketOperation operation : TicketOperation.values()) {
                if (transitions.get(status).containsKey(operation)) {
                    assertEquals(transitions.get(status).get(operation), operations.get(operation).apply(state));
                } else {
                    assertThrows(InvalidTicketOperationException.class,
                            () -> operations.get(operation).apply(state), status + " must reject " + operation);
                }
            }
        }
    }

    @Test
    void reassignmentAndResolutionInputsAreRequired() {
        assertThrows(IllegalArgumentException.class, () -> TicketStates.forStatus(TicketStatus.ASSIGNED)
                .reassign(new TicketAssignment(13, 4, TicketPriority.HIGH, " ")));
        assertThrows(IllegalArgumentException.class, () -> TicketStates.forStatus(TicketStatus.IN_PROGRESS)
                .reassign(new TicketAssignment(13, 4, TicketPriority.HIGH, null)));
        assertThrows(IllegalArgumentException.class, () -> new TicketResolution(" "));
        assertThrows(IllegalArgumentException.class, () -> new ResolutionRejection(" "));
        assertThrows(IllegalArgumentException.class, () -> new ResolutionRejection("x".repeat(1001)));
    }

    @Test
    void closedStateIsTerminalAndInvalidOperationIdentifiesTheRejectedAction() {
        InvalidTicketOperationException error = assertThrows(InvalidTicketOperationException.class,
                () -> TicketStates.forStatus(TicketStatus.CLOSED).start());
        assertEquals(TicketStatus.CLOSED, error.getStatus());
        assertEquals(TicketOperation.START, error.getOperation());
    }
}
