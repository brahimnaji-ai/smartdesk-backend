# Issue #8 ticket persistence contract

## Ticket creation and reads

- Ticket creation is ordinary JPA persistence. The authenticated, active `EMPLOYEE` principal supplies the owner ID; clients cannot submit an owner ID.
- The ticket and its `PENDING` `AI_ANALYSES` row are saved and flushed inside one Spring transaction. An analysis failure rolls back ticket creation.
- Java owns row visibility: employees see owned tickets, technicians see tickets currently assigned to them, and administrators see all tickets. Detail, comments and history use the same visibility check.
- Search currently matches the title and supports exact status, priority, category, and an inclusive/exclusive creation interval. It does not search the CLOB description.

## Protected writes

- `PKG_TICKET_MANAGEMENT` remains the only runtime route for assignment, reassignment, work start, resolution, rejection and employee acceptance.
- `PKG_TICKET_CLASSIFICATION` allows an active administrator to classify only an OPEN ticket. It locks category, actor, then ticket; validates category activity and priority; and records `CLASSIFIED` through the audit trigger.
- `PKG_TICKET_COMMENT_MANAGEMENT` inserts comments after it locks participating user rows in ascending ID order and the ticket row, then rereads status, owner and current technician. It allows the owner employee, current technician or active administrator, and rejects CLOSED tickets.
- APP direct `INSERT` privilege on `COMMENTS` is revoked in V6. Runtime comment writes must use the locking package. Reads remain JPA-backed.
- All packages use the shared datasource transaction, wait at most five seconds for each row lock, and never commit. The JPA persistence context is cleared after package mutations.
- Oracle errors are translated using vendor error numbers; raw SQL messages are not returned to clients.

## Validation

`validate_issue8_ticket_workflow.sql` verifies classification audit, comment access and the closed-ticket rule after V6. `validate_app_privileges.sql` verifies direct comment writes are denied. Two-session testing should hold the ticket row in one session while another attempts a comment and then close the ticket, confirming that comment insertion and closure serialize under the ticket lock. Run these checks on the actual Oracle 26ai PDB before treating Oracle compatibility as verified.
