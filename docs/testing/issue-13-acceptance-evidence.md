# Issue 13 acceptance evidence

Record only checks actually executed against the named disposable Oracle/API environment. Never place passwords, API keys, session cookies, raw ticket descriptions, or unsanitized database dumps in this file or Git.

## Execution record

| Field | Value |
|---|---|
| Execution date/time (UTC) | Not run in this workspace |
| Git commit / application image | Issue #12 main image: record SHA when executing |
| Oracle image / PDB | Oracle 26ai Free / `FREEPDB1` (target; not started here) |
| Docker/Oracle availability | Docker daemon unavailable in this workspace |
| Sanitized test fixture IDs | Not created |
| Evidence location | Attach sanitized local transcripts outside Git; no evidence files attached yet |

## Acceptance matrix

Statuses below are the result of this workspace session. `NOT RUN` is not a pass; execute the cases against a disposable local deployment and update this table with evidence before delivery.

| Criterion | Manual scenario | Status | Evidence / issue |
|---|---|---|---|
| CA-01 | Login, session, CSRF, logout, and password-change behavior using the authentication checklist | NOT RUN - Oracle/API unavailable | `docs/security/manual-authentication-checklist.md` |
| CA-02 | Role and resource authorization for employee, assigned technician, administrator, and unrelated records | NOT RUN - no seeded test accounts | `docs/api/ticket-management.md` |
| CA-03 | Ticket creation, classification, assignment, start, resolution, acceptance, and closure; verify history | NOT RUN - Oracle/API unavailable | `docs/database/issue-8-ticket-contract.md` |
| CA-04 | Rejection requires a reason, returns to the same technician, clears `resolved_at`, and permits a fresh resolution | NOT RUN - Oracle/API unavailable | `docs/database/schema.md`, �5 |
| CA-05 | Comments require an authorized participant, serialize against closure, and reject closed-ticket comments | NOT RUN - Oracle/API unavailable | `docs/api/ticket-management.md` |
| CA-06 | Gemini outage/retry remains bounded; AI output is advisory and does not set official classification | NOT RUN - Gemini disabled; Oracle/API unavailable | `docs/ai/analysis-worker.md` |
| CA-07 | Notifications persist for intended recipients, are recipient-scoped, and event retry is idempotent | NOT RUN - Oracle/API unavailable | `docs/notifications/event-recipient-mapping.md` |
| CA-08 | Admin account/category dependencies and runtime privilege separation | NOT RUN - Oracle unavailable | Run `03-verify-smartdesk-privileges.sql` and admin API checks |
| CA-09 | Workload, reporting views, and seven-day scheduler closure/history/notifications | NOT RUN - Oracle unavailable | `docs/database/administration-exercises.md` |
| CA-11 | Oracle backup/restore and Data Pump export/import demonstrated on disposable data | NOT RUN - Oracle/Docker unavailable | `docs/database/backup-restore-runbook.md` |

The criterion labels are kept aligned with issue #13's requested CA-01-CA-09 and CA-11 coverage. Before treating the record as a formal acceptance sign-off, compare each scenario and expected result with the frozen cahier v2 acceptance wording and add its exact result/evidence. No criterion is waived by this report.

## Automated checks available

Run `.\mvnw.cmd clean verify` on Windows or `./mvnw clean verify` on Linux/macOS. That command covers automated application tests, not Oracle restore drills, Scheduler behavior, live HTTP role scenarios, or a real Gemini outage. Record the actual command output and commit SHA when run; do not replace the manual statuses above based only on Maven success.

## Evidence checklist for the disposable environment

- [ ] Timestamp, commit/image digest, Oracle image tag, PDB, and sanitized fixture IDs recorded.
- [ ] Privilege assertion script 03 succeeds as SYSDBA after bootstrap privilege revocation.
- [ ] Runtime negative-privilege script 04 confirms APP reads granted data but cannot perform DDL/protected ticket status changes.
- [ ] SQL/PLSQL valid and invalid cases include resulting state and history evidence.
- [ ] Scheduler execution shows eligible ticket closure and corresponding history/notification rows.
- [ ] RMAN backup and restore are both completed in isolated source/target instances; file listing alone is insufficient.
- [ ] Data Pump export/import logs and source/target row-count comparison are saved.
- [ ] CA-01-CA-09 and CA-11 statuses updated with actual pass/fail and sanitized evidence references; failures have follow-up issue or remediation.

