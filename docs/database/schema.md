# SmartDesk - Database Schema

**Version:** 2.0 - Approved implementation baseline
**Source of truth:** Cahier des charges v2.0 - D-001 to D-034

## 1. Database Technology

- Oracle AI Database 26ai Free.
- CDB/PDB architecture.
- PDB service: `FREEPDB1`.
- Listener port: `1521`.
- Tablespace: `SMARTDESK_DATA`.
- Docker deployment with persistent storage.
- Spring Data JPA and Spring JDBC.
- Flyway for versioned database migrations.

## 2. Relational Model

The database contains seven main tables, targeting Third Normal Form (3NF).

| Table | Main data and responsibilities |
|---|---|
| `USERS` | Identity, email, password hash, role, activation and specialization |
| `CATEGORIES` | Unique code, name and activation status |
| `TICKETS` | Owner, optional technician, optional category, title, description, priority, status, solution and dates |
| `TICKET_HISTORY` | Ticket, event type, author or system origin, previous and new states, previous and new technicians, reason and date |
| `COMMENTS` | Ticket, author, textual content and date |
| `AI_ANALYSES` | Unique ticket reference, analysis state, attempts, dates, recommendations and optional error |
| `NOTIFICATIONS` | Recipient, ticket, event, message, read status and date |

The approved MCD/MLD/MPD, exact columns, Oracle types, lengths, constraints, index rationale, and privilege matrix are documented in [`issue-2-schema-proposal.md`](issue-2-schema-proposal.md). The Flyway baseline is implemented in `src/main/resources/db/migration/`.

## 3. Relationships

- Each ticket belongs to exactly one employee.
- Each ticket has at most one currently assigned technician.
- Each ticket references at most one official category, mandatory before assignment.
- Each technician references exactly one specialization through `CATEGORIES`.
- Employees and administrators have no specialization.
- Each ticket has exactly one current AI analysis.
- Each comment references a ticket and an author.
- Each history entry references a ticket and records an author or system origin.
- Each notification references a ticket and a recipient.

Exact cardinalities must be formalized in the conceptual and logical data models.

## 4. Business Values

### User Roles

- `EMPLOYEE`
- `TECHNICIAN`
- `ADMIN`

### Ticket Statuses

- `OPEN`
- `ASSIGNED`
- `IN_PROGRESS`
- `RESOLVED`
- `CLOSED`

### Ticket Priorities

- `LOW`
- `MEDIUM`
- `HIGH`
- `CRITICAL`

### AI Analysis Statuses

- `PENDING`
- `PROCESSING`
- `COMPLETED`
- `FAILED`

### Notification Statuses

- `READ`
- `UNREAD`

### Initial Categories

- `NETWORK`
- `SOFTWARE`
- `HARDWARE`
- `DATABASE`
- `ACCESS`
- `OTHER`

## 5. Integrity and Business Rules

### Users and Categories

- User email addresses must be unique.
- Category codes must be unique.
- Accounts and categories must not be physically deleted.
- Technician deactivation or specialization changes are prohibited while the technician has non-closed assigned tickets.
- Inactive categories cannot be used for new classifications or specializations.
- Category deactivation is prohibited when active technicians or non-closed tickets depend on it.

### Tickets

- Initial status is `OPEN`.
- Official category and priority are mandatory before assignment.
- Assigned technicians must be active and have a compatible specialization.
- Reassignment requires a different technician and a reason.
- Resolution requires a written solution.
- Rejection requires a reason and preserves the assigned technician.
- `CLOSED` is a terminal state.
- `OPEN` tickets have no assigned technician; every state after `OPEN` requires one.
- Rejecting a resolution clears `resolved_at`; a subsequent resolution sets a new timestamp.
- Automatic closure occurs after seven days without an employee response following resolution.
- The closure deadline restarts after each resolution.

### Comments and History

- Comments are immutable.
- Comments cannot be added to closed tickets.
- Comment creation must lock and revalidate the ticket before insertion to serialize against concurrent closure; the business operation is deferred to its assigned issue.
- Comments do not modify ticket status.
- State transitions and assignment changes must be recorded.
- History must preserve previous and new assignments.
- History must be protected against unauthorized modifications.

### AI Analyses

- Ticket creation and creation of its `PENDING` analysis are atomic.
- One current analysis per ticket.
- Maximum three attempts for temporary failures.
- Interrupted executions must be recoverable.
- Worker updates must match the current attempt number and processing token atomically; stale updates affect no row.
- AI recommendations remain separate from official classification values.
- Gemini calls execute outside Oracle transactions.

### Notifications

- Notifications are persistent and linked to tickets.
- Notifications are accessible only to their recipients.
- Oracle generates automatic closure notifications.
- Each notification event occurrence has a stable event UUID reused on retry; a unique `(event_id, recipient_user_id)` constraint deduplicates retries without suppressing repeated event types.
- Email and WebSocket delivery are excluded.
- Java ticket notifications are written synchronously in the ticket operation's Spring/Oracle transaction; the approved recipient mapping is documented in [`docs/notifications/event-recipient-mapping.md`](../notifications/event-recipient-mapping.md) and the boundary in ADR-006.

### Technician Workload

- Workload is calculated dynamically.
- Only `ASSIGNED` and `IN_PROGRESS` tickets contribute to active workload.
- No stored workload counter or maximum workload limit.

## 6. Oracle PL/SQL Objects

The following object names are indicative, as defined in the specification.

| Object | Responsibility |
|---|---|
| `PKG_TICKET_MANAGEMENT` | Assignment, reassignment, start, resolution, rejection and closure |
| `PKG_USER_MANAGEMENT` | Account deactivation, specialization changes and dependency checks |
| `PKG_CATEGORY_MANAGEMENT` | Dependency validation before category deactivation |
| Functions, cursors and views | Workload, non-closed tickets, resolution duration and reporting |
| `TRG_TICKET_HISTORY_AUDIT` | Same-transaction history for creation, state, assignment and classification changes |
| `DBMS_SCHEDULER` | Daily automatic closure and associated notifications |

Issue #3 implements the ticket, user and category packages, audit context and ticket history trigger in `V3__ticket_user_category_business_operations.sql`. Issue #4 adds the daily seven-day closure job, automatic closure notifications and reporting views in V4. Issue #6 extends protected account/category administration in `V5__admin_account_and_category_management.sql`; see [`issue-6-admin-contract.md`](issue-6-admin-contract.md). The locking and audit-context boundary is recorded in [`adr-001-transaction-locking-and-history-context.md`](adr-001-transaction-locking-and-history-context.md); Scheduler/report semantics are in [`adr-002-scheduler-notifications-and-reporting.md`](adr-002-scheduler-notifications-and-reporting.md). Java business packages do not commit; the Scheduler entry point owns its transaction. Oracle 26ai instance validation is required before merge.

## 7. Oracle Accounts and Privileges

| Account | Responsibility |
|---|---|
| DBA | Tablespace, accounts, roles, privileges, administration and backups |
| `SMARTDESK_OWNER` | Schema ownership, Flyway migrations and database objects |
| `SMARTDESK_APP` | Restricted runtime access |

### Security Rules

- Runtime connections must not use `SYS` or `SYSTEM`.
- Runtime access must not permit DDL operations.
- Protected attributes must not be directly modified by the runtime account.
- Account creation uses `PKG_USER_MANAGEMENT` for role/specialization validation; ticket creation remains ordinary JPA persistence with employee-owner validation.
- History auditing must write in the same transaction as the ticket mutation; no autonomous history transaction. Trigger and transaction-scoped audit context are deferred to issue #3.
- Protected operations must be executed through authorized PL/SQL packages.
- Database credentials must remain outside Git.
- Oracle accounts are independent of business user accounts.

## 8. Persistence and Transactions

- Use JPA for reads and ordinary persistence.
- Use Spring JDBC for protected PL/SQL operations and specific reports.
- Use the same application datasource with coordinated transactions.
- Java orchestrates application transactions.
- Oracle performs authoritative validations and atomic updates.
- Application procedures must not commit transactions prematurely.
- Oracle Scheduler jobs manage their own transactions.
- Concurrent operations must use a consistent locking strategy.
- Revalidate protected data under lock.
- Synchronize the JPA persistence context after PL/SQL modifications.
- Translate Oracle errors into explicit business exceptions.

## 9. Schema Management

- Target Third Normal Form (3NF).
- Define primary keys, foreign keys, unique constraints and check constraints.
- Use CLOB for long textual content.
- Define explicit temporal attributes.
- Justify database indexes.
- Separate Oracle administration scripts from Flyway migrations.
- Applied migrations must remain immutable.
- Configure Hibernate with `ddl-auto: validate`.
- Automatic ORM schema generation is prohibited.

## 10. Database Deliverables

- Conceptual Data Model (MCD).
- Logical Data Model (MLD).
- Physical Data Model (MPD Oracle).
- DDL and DML scripts.
- Demonstration data.
- Administration scripts.
- Flyway migrations.
- PL/SQL packages, procedures, functions, cursors, views and triggers.
- Oracle Scheduler job.
- Manual SQL test scripts.
- Data dictionary, auditing and monitoring documentation.
- RMAN backup and restoration demonstration.
- Data Pump export/import demonstration.

## 11. Open implementation questions deferred to later issues

Issue #2's physical model, identity strategy, lengths, defaults, event identifiers, seed rows, indexes, and OWNER/APP grants are approved in [`issue-2-schema-proposal.md`](issue-2-schema-proposal.md) and implemented in the Flyway baseline. Actual-instance Oracle verification remains a deployment prerequisite. The following behavioral details belong to later issues:

- Employee deactivation and emergency suspension rules.
- Classification changes after assignment.
- Java/Oracle notification consistency.
- AI worker execution timeout and recovery details.
The detailed locking strategy was resolved for issue #3 in ADR-001.

Resolve these details within their corresponding issues before implementing those behaviors.

## 12. References

Cahier des charges v2.0:

- Section 04 - Business rules and lifecycle.
- Section 05 - Additional business rules.
- Section 06 - AI and notifications.
- Section 08 - Oracle design and administration.
- Section 09 - Oracle administration and transactions.
- Section 10 - Technical architecture and security.
- Section 12 - Acceptance criteria and scope.
- Section 13 - Validated decisions.

