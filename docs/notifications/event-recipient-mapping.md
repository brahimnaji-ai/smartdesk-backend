# Notification event and recipient mapping

Java notifications are persisted synchronously in the same Oracle transaction as the ticket operation. Oracle Scheduler continues to create automatic-closure notifications in its own transaction.

| Event | Recipient rule | Origin |
|---|---|---|
| `TICKET_CREATED` | Every active administrator | Java Observer |
| `TICKET_ASSIGNED` | Newly assigned technician | Java Observer |
| `TICKET_REASSIGNED` | Previous and new technicians | Java Observer |
| `TICKET_STARTED` | Ticket owner | Java Observer |
| `TICKET_RESOLVED` | Ticket owner | Java Observer |
| `TICKET_REJECTED` | Assigned technician | Java Observer |
| `TICKET_MANUALLY_CLOSED` | Assigned technician | Java Observer |
| `COMMENT_ADDED` | Owner and assigned technician, excluding the author | Java Observer |
| `TICKET_AUTO_CLOSED` | Ticket owner and assigned technician | Oracle Scheduler only |

Each Java event receives one UUID that is shared by its recipient rows. Protected lifecycle operations also use that UUID as their Oracle audit context ID. The `UQ_NOTIF_EVENT_RECIPIENT` unique constraint and a recipient-scoped existence check prevent duplicate rows when an event is delivered again with the same ID.

Messages contain the event and ticket ID only. Ticket descriptions and comment bodies are not copied into notification text.

The transaction boundary and its consequences are recorded in [`adr-006-java-notification-transaction-boundary.md`](../architecture/adr-006-java-notification-transaction-boundary.md).
