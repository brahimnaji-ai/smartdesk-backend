# Oracle 26ai manual validation

Run the DBA privilege reconciliation as SYSDBA once for both fresh and already-provisioned PDBs:

```sql
@docker/oracle/admin/01-configure-smartdesk-privileges.sql
```

After Flyway successfully applies V3, run `@docker/oracle/admin/02-revoke-owner-context-bootstrap-privilege.sql` as SYSDBA. This removes `CREATE ANY CONTEXT` from `SMARTDESK_OWNER`; the created context and its trusted package remain usable. `SMARTDESK_OWNER` retains `CREATE JOB` for V4's Scheduler job. A clean rebuild must run the provisioning script before Flyway and revoke the context bootstrap privilege after V3.

Run the migrations by starting the application with valid local `.env` values. Flyway connects as `SMARTDESK_OWNER`; the runtime datasource connects as `SMARTDESK_APP`:

```powershell
docker compose up --wait
```

Then connect to `FREEPDB1` with SQL*Plus as `SMARTDESK_OWNER` and run `validate_owner_schema.sql`, `validate_constraints.sql`, and `validate_issue3_packages.sql`. Those scripts roll back their fixture rows. Run `validate_issue4_scheduler_and_reports.sql` only on a disposable database: its call to `PKG_SCHEDULER_MAINTENANCE.RUN_DAILY` commits the session transaction, so its fixtures persist. Connect separately as `SMARTDESK_APP` and run `validate_app_privileges.sql` to verify schema-qualified access, report view grants and denied history/protected writes.

The SQL scripts cover the seven-table count, keys/indexes/seeds, schema-qualified reads, denied DDL/protected writes, ticket constraints and AI compare-and-set behavior, Issue #3 account creation/ticket lifecycle/history, Issue #4 automatic closure, paired notifications, deadline restart, workload and report views, Issue #6 account/category packages, and Issue #8 classification and locked comment writes. Run `validate_issue6_admin.sql` with disposable fixture IDs after V5; run `validate_issue8_ticket_workflow.sql` after V6; run `validate_app_privileges.sql` after V6 to verify package grants and direct comment-write denial.

## Issue #4 two-session concurrency validation (required)

Use a disposable Oracle dataset and a RESOLVED ticket whose deadline has expired. Do not run the committed fixture script concurrently.

1. **Session A:** call `pkg_ticket_management.reject_resolution(ticket_id, employee_id, 'Still failing')` and leave the transaction uncommitted.
2. **Session B:** call `pkg_scheduler_maintenance.run_daily`. It should wait for the ticket lock; if Session A commits, the Scheduler must re-read the row and leave it `IN_PROGRESS`, with no automatic-close notifications.
3. Reverse the race: have Session A run the Scheduler procedure first. Session B's rejection must wait, then fail the package's invalid-transition check after the close commits. The ticket remains `CLOSED` with exactly two automatic-close notices.
4. Also hold the ticket lock without committing in Session A. Session B's Scheduler call must skip that row after the five-second lock timeout; a later run may close it if it remains eligible.

Record Oracle version, wait duration, status, history, and notification rows. The daily job is scheduled at 02:00 in the database session time zone. Verify job status with `SELECT job_name, enabled, state, repeat_interval FROM user_scheduler_jobs WHERE job_name = 'AUTO_CLOSE_RESOLVED_TICKETS_DAILY';`.

## Two-session concurrency validation (required)

Use two SQL*Plus sessions as `SMARTDESK_OWNER` after creating a disposable OPEN ticket with an active category, employee, and eligible technician. Do not run the rollback fixture script at the same time.

1. **Session A:** call `PKG_TICKET_MANAGEMENT.ASSIGN_TICKET` for the ticket and leave the transaction uncommitted.
2. **Session B:** call `ASSIGN_TICKET` for the same ticket with another eligible technician. It must wait on the ticket row.
3. **Session A:** `COMMIT`.
4. **Session B:** it must re-read the locked row and fail with `ORA-20001 INVALID_TRANSITION`; the ticket must still have exactly one assignment history row.
5. Repeat while Session A holds the ticket row with `SELECT ... FOR UPDATE` and does not release it. Session B must fail after the bounded wait with `ORA-20013 RESOURCE_BUSY`. Roll back both sessions.

Record the Oracle banner, elapsed wait, returned error and final ticket/history rows. These checks require a live Oracle 26ai instance; no Oracle result is implied by running Maven.

Also confirm the Oracle release using the DBA session (`SELECT banner FROM v$version;`) and verify that `SMARTDESK_APP` cannot modify protected columns. Start the API and confirm startup completes with Hibernate `ddl-auto: validate`. Re-run Compose once to confirm Flyway reports no pending migration. Record the exact Oracle banner and results before treating Oracle compatibility as verified.

