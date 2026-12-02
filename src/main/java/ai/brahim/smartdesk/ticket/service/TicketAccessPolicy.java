package ai.brahim.smartdesk.ticket.service;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.ticket.domain.TicketEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TicketAccessPolicy {
    public void requireVisible(TicketEntity ticket, SecurityUser actor) {
        boolean visible = switch (actor.role()) {
            case "ADMIN" -> true;
            case "EMPLOYEE" -> ticket.getOwnerUserId().equals(actor.userId());
            case "TECHNICIAN" -> actor.userId().equals(ticket.getAssignedTechnicianUserId());
            default -> false;
        };
        if (!visible) {
            throw new TicketOperationException("TICKET_NOT_FOUND", "Ticket not found", HttpStatus.NOT_FOUND);
        }
    }

    public void requireRole(SecurityUser actor, String role) {
        if (!role.equals(actor.role())) {
            throw new TicketOperationException("ACTOR_NOT_AUTHORIZED", "You are not authorized for this operation",
                    HttpStatus.FORBIDDEN);
        }
    }
}
