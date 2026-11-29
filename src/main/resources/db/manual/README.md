# Oracle 26ai manual validation

Run the DBA privilege reconciliation as SYSDBA once for both fresh and already-provisioned PDBs:

```sql
@docker/oracle/admin/01-configure-smartdesk-privileges.sql
```

Run the migrations by starting the application with valid local `.env` values. Flyway connects as `SMARTDESK_OWNER`; the runtime datasource connects as `SMARTDESK_APP`:

```powershell
docker compose up --wait
```

Then connect to `FREEPDB1` with SQL*Plus as `SMARTDESK_OWNER` and run `validate_owner_schema.sql` and `validate_constraints.sql`. `validate_constraints.sql` rolls back its fixture rows. Connect separately as `SMARTDESK_APP` and run `validate_app_privileges.sql` to verify schema-qualified access and denied privileges.

The SQL scripts cover the seven-table count, keys/indexes/seeds, schema-qualified reads, denied DDL/protected writes, ticket state checks, resolution rejection/re-resolution shape, JSON validation, and a compare-and-set AI claim example. They do not implement the later package, trigger, comment service, or Scheduler behavior.

Also confirm the Oracle release using the DBA session (`SELECT banner FROM v$version;`) and verify that `SMARTDESK_APP` cannot modify protected columns. Start the API and confirm startup completes with Hibernate `ddl-auto: validate`. Re-run Compose once to confirm Flyway reports no pending migration. Record the exact Oracle banner and results before treating Oracle compatibility as verified.

