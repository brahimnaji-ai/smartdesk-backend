# ADR-002: Scheduler closure, notifications, and reporting semantics

- **Status:** Accepted as the issue #4 implementation decision (2026-12-01)
- **Scope:** Oracle scheduled closure, dynamic workload, and specified reports

## Decisions

1. Run the automatic-close job daily at 02:00 in the database session's time zone. The job selects RESOLVED tickets with `resolved_at <= SYSTIMESTAMP - INTERVAL '7' DAY`, locks each ticket with `FOR UPDATE WAIT 5`, then rechecks status and deadline under the lock. A lock timeout skips that ticket until the next daily run.
2. The job creates one UUID per closure occurrence and uses it for the `AUTO_CLOSED` history context and both recipient notification rows. The existing `(event_id, recipient_user_id)` unique key makes a repeated insert idempotent while different closure occurrences retain different IDs.
3. Ticket status, `closed_at`, trigger-generated history, and the two Oracle-generated notifications are one transaction. The Scheduler entry point owns and commits this transaction after its batch; on unexpected errors it rolls the batch back and rethrows. Java lifecycle packages continue to avoid commits.
4. Workload includes active technicians and counts only their currently ASSIGNED and IN_PROGRESS tickets; technicians with no tickets appear with zero.
5. Status, category, and priority reports count current tickets. Null category and priority values are grouped as `UNCLASSIFIED` and `UNSET` respectively.
6. Average resolution duration is measured in hours over tickets currently RESOLVED or CLOSED, using each ticket's latest `resolved_at`. This avoids counting multiple resolution cycles because the schema stores only the current resolution timestamp.
7. Tickets handled per technician count distinct ticket/technician pairs appearing as either the prior or new technician in ticket history, so reassignment does not double-count one ticket for the same technician.
8. `SMARTDESK_OWNER` retains `CREATE JOB`; `SMARTDESK_APP` receives no Scheduler privilege and no execute grant on the maintenance package.

## Consequences and validation

No tables are added. Reporting is exposed through read-only views. The job's once-daily cadence means rows that become eligible just after a run may close at the following day's run. A live Oracle 26ai instance is required to validate Scheduler execution, view compilation, privilege behavior, and concurrent rejection.

