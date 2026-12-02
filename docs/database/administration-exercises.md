# Oracle administration and privilege exercises

These exercises are for a disposable SmartDesk Oracle 26ai Free PDB. Use sanitized demo accounts and data only. They do not create business users, grant permanent privileges, or change application data. Keep passwords in `.env` or an interactive SQL*Plus prompt; do not put credentials in command history or evidence.

## Provisioning and role boundaries

1. Start a fresh local stack using the procedure in [local development](../deployment/local-development.md). Bootstrap creates `SMARTDESK_OWNER`, `SMARTDESK_APP`, `SMARTDESK_RUNTIME_ROLE`, and `SMARTDESK_DATA`.
2. Run Flyway through the API startup. Once V3 has created `SMARTDESK_AUDIT_CTX`, connect as SYSDBA and execute `docker/oracle/admin/02-revoke-owner-context-bootstrap-privilege.sql`.
3. Run the read-only assertions in `docker/oracle/admin/03-verify-smartdesk-privileges.sql` as SYSDBA. A zero exit code and `PRIVILEGE_CHECK=PASS` demonstrate the account and grant boundary.
4. Connect as `SMARTDESK_APP` and run `docker/oracle/admin/04-runtime-negative-privilege-check.sql`. The SELECT must succeed; table creation and direct ticket status updates must be rejected with insufficient privileges.
5. Save the sanitized output, timestamp, Oracle image tag, PDB name, and script revision in the evidence directory described in [issue 13 acceptance evidence](../testing/issue-13-acceptance-evidence.md).

Run the SYSDBA assertion from PowerShell 7.4+ at the repository root:

```powershell
Get-Content -Raw docker/oracle/admin/03-verify-smartdesk-privileges.sql |
  docker compose exec -T oracle-db sqlplus -s "/ as sysdba"
```

For the APP negative test, copy the script into the container and connect interactively so SQL*Plus prompts for the password instead of putting it in shell history:

```powershell
$oracleContainer = docker compose ps -q oracle-db
docker cp docker/oracle/admin/04-runtime-negative-privilege-check.sql "${oracleContainer}:/tmp/issue13-runtime-check.sql"
docker compose exec -it oracle-db sqlplus /nolog
```

At the SQL*Plus prompt, run `CONNECT SMARTDESK_APP@//localhost:1521/FREEPDB1`, enter the local password when prompted, then run `@/tmp/issue13-runtime-check.sql`.

## Dictionary, auditing, and monitoring queries

Run the following as `SMARTDESK_OWNER` in `FREEPDB1` for schema objects and business audit evidence:

```sql
SELECT object_type, object_name, status
  FROM user_objects
 ORDER BY object_type, object_name;

SELECT table_name, constraint_name, constraint_type, status, validated
  FROM user_constraints
 ORDER BY table_name, constraint_name;

SELECT name, type, line, position, text
  FROM user_errors
 ORDER BY name, sequence;

SELECT ticket_id, event_type, origin, actor_user_id, previous_status, new_status,
       previous_technician_user_id, new_technician_user_id, occurred_at, audit_context_id
  FROM ticket_history
 ORDER BY occurred_at DESC FETCH FIRST 50 ROWS ONLY;

SELECT status, COUNT(*) AS ticket_count FROM tickets GROUP BY status ORDER BY status;
SELECT * FROM vw_technician_workload ORDER BY technician_user_id;
SELECT * FROM vw_average_resolution_duration;
```

Run the following as SYSDBA to capture administrative status and recent job outcomes. These are the same read-only areas checked by script 03:

```sql
ALTER SESSION SET CONTAINER = FREEPDB1;
SELECT username, account_status, default_tablespace FROM dba_users
 WHERE username IN ('SMARTDESK_OWNER', 'SMARTDESK_APP') ORDER BY username;
SELECT grantee, privilege FROM dba_sys_privs
 WHERE grantee IN ('SMARTDESK_OWNER', 'SMARTDESK_APP') ORDER BY grantee, privilege;
SELECT owner, job_name, enabled, state, last_start_date, last_run_duration
  FROM dba_scheduler_jobs WHERE owner = 'SMARTDESK_OWNER';
SELECT log_date, status, error#, additional_info
  FROM dba_scheduler_job_run_details WHERE owner = 'SMARTDESK_OWNER'
 ORDER BY log_date DESC FETCH FIRST 20 ROWS ONLY;
```

`TICKET_HISTORY` is the application's immutable, same-transaction business audit. Oracle unified auditing configuration and retention are instance policies; this project does not enable, alter, or promise an audit retention period. Capture only the database audit configuration relevant to the demonstration, and record instance policy as out of project scope.

## SQL and PL/SQL transaction exercise

Use accounts and IDs created through the documented API in a disposable database. Never use guessed IDs. As `SMARTDESK_APP`, verify that `SMARTDESK_RUNTIME_ROLE` permits SELECT and the explicitly granted ordinary inserts/column updates, but cannot directly change protected ticket lifecycle state or edit history. Then use the API to execute assignment, start, resolution, rejection, and closure; verify `TICKET_HISTORY` has one same-transaction row per successful protected change.

Exercise valid and invalid transitions using the API contract and the manual cases in [issue 8 ticket contract](issue-8-ticket-contract.md): attempt to assign a non-OPEN ticket, start as a different technician, resolve without a solution, reject without a reason, close before resolution, comment on a closed ticket, and directly update status as APP. Record HTTP/business error code and resulting ticket/history state. For the rejected-resolution case, verify `resolved_at` is cleared and set to a newer value after the next resolution.

For workload and report checks, make one ticket each in `ASSIGNED`, `IN_PROGRESS`, and `CLOSED`; confirm only the first two contribute to `VW_TECHNICIAN_WORKLOAD`. Confirm each report view returns data matching the test records. For the scheduler, use only a disposable test ticket and the scheduler contract in ADR-002. Do not change production scheduler settings or manually backdate real records.

## Backup and Data Pump

Follow the isolated procedure in [RMAN and Data Pump runbook](backup-restore-runbook.md). Backups and exports contain database content even when the demo data is sanitized; keep them local, restrict access, and remove them when the exercise is complete. No backup or export operation is run automatically by these scripts.

