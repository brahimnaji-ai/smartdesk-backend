# Oracle 26ai manual validation

Run the DBA privilege reconciliation as SYSDBA once for both fresh and already-provisioned PDBs:

```sql
@docker/oracle/admin/01-configure-smartdesk-privileges.sql
```

After Flyway successfully applies V3, run `@docker/oracle/admin/02-revoke-owner-context-bootstrap-privilege.sql` as SYSDBA. This removes `CREATE ANY CONTEXT` from `SMARTDESK_OWNER`; the created context and its trusted package remain usable. A clean rebuild must run the provisioning script before Flyway and revoke again afterward.

Run the migrations by starting the application with valid local `.env` values. Flyway connects as `SMARTDESK_OWNER`; the runtime datasource connects as `SMARTDESK_APP`:

```powershell
docker compose up --wait
```

Then connect to `FREEPDB1` with SQL*Plus as `SMARTDESK_OWNER` and run `validate_owner_schema.sql`, `validate_constraints.sql`, and `validate_issue3_packages.sql`. The validation scripts roll back their fixture rows. Connect separately as `SMARTDESK_APP` and run `validate_app_privileges.sql` to verify schema-qualified access, package grants and denied history/protected writes.

The SQL scripts cover the seven-table count, keys/indexes/seeds, schema-qualified reads, denied DDL/protected writes, ticket constraints and AI compare-and-set behavior, plus Issue #3 account creation, ticket lifecycle operations, rollback, history, and dependency checks.

## Two-session concurrency validation (required)

Use two SQL*Plus sessions as `SMARTDESK_OWNER` after creating a disposable OPEN ticket with an active category, employee, and eligible technician. Do not run the rollback fixture script at the same time.

1. **Session A:** call `PKG_TICKET_MANAGEMENT.ASSIGN_TICKET` for the ticket and leave the transaction uncommitted.
2. **Session B:** call `ASSIGN_TICKET` for the same ticket with another eligible technician. It must wait on the ticket row.
3. **Session A:** `COMMIT`.
4. **Session B:** it must re-read the locked row and fail with `ORA-20001 INVALID_TRANSITION`; the ticket must still have exactly one assignment history row.
5. Repeat while Session A holds the ticket row with `SELECT ... FOR UPDATE` and does not release it. Session B must fail after the bounded wait with `ORA-20013 RESOURCE_BUSY`. Roll back both sessions.

Record the Oracle banner, elapsed wait, returned error and final ticket/history rows. These checks require a live Oracle 26ai instance; no Oracle result is implied by running Maven.

Also confirm the Oracle release using the DBA session (`SELECT banner FROM v$version;`) and verify that `SMARTDESK_APP` cannot modify protected columns. Start the API and confirm startup completes with Hibernate `ddl-auto: validate`. Re-run Compose once to confirm Flyway reports no pending migration. Record the exact Oracle banner and results before treating Oracle compatibility as verified.

