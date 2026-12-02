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

## Frozen acceptance matrix

The criterion descriptions below are copied from Cahier v2, section 12. `NOT RUN` is not a pass and no criterion is waived by this record.

| Criterion | Frozen requirement | Status in this workspace | Evidence / procedure |
|---|---|---|---|
| CA-01 | An authenticated employee creates and reads only their own tickets | NOT RUN - live Oracle/API unavailable | `docs/api/ticket-management.md`; `docs/security/manual-authentication-checklist.md` |
| CA-02 | Admin classifies and assigns to active compatible technician; invalid assignment is rejected | NOT RUN - live Oracle/API unavailable | Ticket API and V3 procedure; `docs/database/issue-8-ticket-contract.md` |
| CA-03 | Allowed transitions, reasoned reassignment/rejection and closure work; forbidden transitions fail | NOT RUN - live Oracle/API unavailable | V3 package; `docs/database/administration-exercises.md` |
| CA-04 | Daily job closes only eligible tickets after seven days and creates notifications | NOT RUN - Oracle Scheduler unavailable | V4 job/package; `docs/database/adr-002-scheduler-notifications-and-reporting.md` |
| CA-05 | Technician deactivation and specialization change respect dependencies | NOT RUN - Oracle/API unavailable | V5 procedures; `docs/api/admin-management.md` |
| CA-06 | History records transitions, assignments and reasons; comments are immutable | NOT RUN - Oracle/API unavailable | V3 audit trigger; V6 comment procedures; administration exercise |
| CA-07 | Gemini recommendations validate/persist separately, retries are limited, and AI outage does not block core ticket work | NOT RUN - Oracle/API unavailable; Gemini disabled | `docs/ai/analysis-worker.md`; mocked automated tests do not replace the live scenario |
| CA-08 | Notifications are private, readable, and markable as read | NOT RUN - Oracle/API unavailable | `docs/notifications/event-recipient-mapping.md`; live REST check |
| CA-09 | Workload/reports are Oracle-calculated; runtime cannot directly modify protected attributes | NOT RUN - Oracle unavailable | Run `docker/oracle/admin/03-verify-smartdesk-privileges.sql`, script 04, and report queries |
| CA-10 | Eight diagrams and six patterns are coherent/documented; Oracle scripts are executable | NOT RUN - PlantUML renderer and Oracle unavailable | Issue #14 traceability matrix; UML render and Oracle script procedures |
| CA-11 | Compose starts two services; CI/GHCR work; unit tests and manual scenarios are documented | PARTIAL - CI, tests and GHCR publication passed; Compose/manual scenarios NOT RUN | Workflow runs after #12 and #13; local development and release readiness docs |

## Automated checks

GitHub Actions `clean verify` passed for issue #13 commit `24ba5eadeb1f1178e59d468db062ebe72883e91e`. The local `.\mvnw.cmd --batch-mode clean verify` attempt failed before Maven began because the shared artifact-cache lock under `C:\Users\HP\.m2\repository\.locks` could not be opened. The local failure is not a test result. CI does not execute the Oracle restore drill, Scheduler, live HTTP authorization, or real Gemini outage scenarios.

## Evidence checklist for the disposable environment

- [ ] Timestamp, commit/image digest, Oracle image tag, PDB and sanitized fixture IDs recorded.
- [ ] Privilege assertion script 03 succeeds after bootstrap privilege revocation.
- [ ] Runtime negative-privilege script 04 confirms APP reads granted data but cannot perform DDL/protected status changes.
- [ ] SQL/PLSQL valid and invalid cases include resulting state and history evidence.
- [ ] Scheduler execution shows eligible ticket closure and corresponding history/notifications.
- [ ] RMAN backup and restore complete in isolated source/target instances; a file listing alone is insufficient.
- [ ] Data Pump export/import logs and source/target row-count comparison are saved.
- [ ] CA-01-CA-11 updated with actual pass/fail and sanitized evidence references; failures have follow-up issue or remediation.

