import type { Session, Ticket } from './api';

export function ticketActions(ticket: Ticket, session: Session) {
  const owner = session.role === 'EMPLOYEE' && ticket.ownerUserId === session.userId;
  const assignee = session.role === 'TECHNICIAN' && ticket.assignedTechnicianUserId === session.userId;
  const admin = session.role === 'ADMIN';
  return {
    review: owner && ticket.status === 'RESOLVED',
    start: assignee && ticket.status === 'ASSIGNED',
    resolve: assignee && ticket.status === 'IN_PROGRESS',
    classify: admin && ticket.status === 'OPEN',
    assign: admin && ticket.status === 'OPEN',
    reassign: admin && (ticket.status === 'ASSIGNED' || ticket.status === 'IN_PROGRESS'),
    comment: ticket.status !== 'CLOSED'
  };
}
