# SmartDesk v2 implementation traceability

The frozen [cahier des charges v2.0](../specifications/SmartDesk_Cahier_des_charges_v2.pdf) is authoritative. Statuses distinguish implementation and automated evidence from manual Oracle/API evidence. A passing unit test or CI run does not prove an Oracle-specific acceptance scenario.

## Validated decisions

| Decision | Approved scope | Implementation and evidence | Status / remaining validation |
|---|---|---|---|
| D-001 | Internal company IT service | Modular backend and internal incident domain: `docs/architecture/overview.md`, `ticket` feature | Implemented |
| D-002 | Incident management only | Ticket API and schema: `docs/api/ticket-management.md`, `docs/database/schema.md` | Implemented; no service-request/billing scope |
| D-003 | Employee, technician, administrator | Session security, roles and API authorization: `docs/security/manual-authentication-checklist.md`, `src/main/java/ai/brahim/smartdesk/security/` | Automated security tests; live authorization acceptance not run |
| D-004 | Manual assignment by administrator | Ticket API, `PKG_TICKET_MANAGEMENT.ASSIGN_TICKET`, admin controller/service tests | Implemented; Oracle execution not run |
| D-005 | OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED | `TicketStatus`, state classes, V3 package and DB checks | Unit tests present; Oracle execution not run |
| D-006 | Employee validates and closes | `POST /api/tickets/{id}/resolution/accept`, V3 close procedure | Implemented; REST/Oracle acceptance not run |
| D-007 | Rejection returns to IN_PROGRESS with same technician and reason | `POST /api/tickets/{id}/resolution/reject`, V3, `docs/database/issue-8-ticket-contract.md` | Implemented; Oracle acceptance not run |
| D-008 | Automatic closure after seven days through DBMS_SCHEDULER | V4 `PKG_SCHEDULER_MAINTENANCE`, job and closure notifications | SQL exists; scheduler execution not run |
| D-009 | AI analysis starts after creation; suggestions stay separate | Persistent `AI_ANALYSES`, analysis facade/worker, `docs/ai/analysis-worker.md` | Automated mocked tests; live provider/manual outage check not run |
| D-010 | Administrator controls official classification before assignment | Classification endpoint and V3/V6 protected operations | Implemented; Oracle/API scenario not run |
| D-011 | One specialization per technician | `USERS.SPECIALIZATION_CATEGORY_ID`, constraints and admin procedures | Implemented; Oracle execution not run |
| D-012 | Dynamic technician workload, no maximum | `VW_TECHNICIAN_WORKLOAD`, `docs/database/administration-exercises.md` | SQL exists; report query not run |
| D-013 | Reassignment allowed in ASSIGNED/IN_PROGRESS with reason and audit | V3 `REASSIGN_TICKET`, ticket history trigger | Implemented; Oracle execution not run |
| D-014 | Persistent immutable text comments | Comments schema, `PKG_TICKET_COMMENT_MANAGEMENT`, API contract | Automated service tests; Oracle race check not run |
| D-015 | Internal READ/UNREAD notifications | Notification feature and `docs/notifications/event-recipient-mapping.md` | Automated unit tests; Oracle/API acceptance not run |
| D-016 | Administer categories; deactivate logically | Admin API and category management packages | Automated service tests; Oracle acceptance not run |
| D-017 | Admin-managed accounts; no public signup | Admin user API and `PKG_USER_MANAGEMENT` | Automated service/security tests; live REST check not run |
| D-018 | Block technician deactivation with unfinished dependencies | User management package and API error mapping | Automated service tests; Oracle acceptance not run |
| D-019 | Conditional technician specialization changes | Admin API and protected user-management procedure | Automated service tests; Oracle acceptance not run |
| D-020 | Java/PLSQL hybrid responsibility boundary | `docs/database/schema.md`, ADRs 001/002/006, JDBC repositories | Implemented; manual database validation outstanding |
| D-021 | Spring Security sessions, BCrypt, RBAC | Security configuration, auth endpoints and security tests | Automated tests; live session/API checks not run |
| D-022 | Builder, Factory Method, Adapter, Facade, State, Observer | `docs/architecture/design-patterns.md` and feature-package implementations | Implemented; UML render/visual review outstanding |
| D-023 | Spring Data JPA plus Spring JDBC | Persistence packages and architecture docs | Implemented; `clean verify` passed in issue #13 GitHub Actions |
| D-024 | Separate admin scripts and Flyway | `docker/oracle/`, `src/main/resources/db/migration/` | Implemented; Oracle migrations not run in this workspace |
| D-025 | Separate schema owner and restricted runtime account | `SMARTDESK_OWNER`, `SMARTDESK_APP`, runtime role, admin scripts | Scripts added; privilege assertions not run without Oracle |
| D-026 | Feature-based layered architecture | `docs/architecture/package-structure.md`, Java package tree | Implemented |
| D-027 | Seven core tables, 3NF target | V1 migration and `docs/database/schema.md` | Implemented; Oracle schema validation outstanding |
| D-028 | Persistent AI work with at most three attempts | `AI_ANALYSES`, claim/recovery services, ADR-005 | Automated tests; Oracle worker acceptance not run |
| D-029 | Basic academic tests | JUnit/Mockito suite in `src/test/java/` | GitHub Actions `clean verify` passed on issue #13 PR; local Maven cache lock prevented a local run |
| D-030 | CI and GHCR image delivery | `.github/workflows/ci.yml`, `Dockerfile`, Compose deployment docs | Main CI and GHCR publication passed after issue #12 merge |
| D-031 | Oracle AI Database 26ai Free in Docker | Compose image pin and Oracle setup scripts | Compose/Oracle runtime unavailable locally; not verified here |
| D-032 | Backend only; no graphical frontend | REST backend and repository scope | Implemented |
| D-033 | Logging, Actuator and health checks | Actuator/security configuration, Compose readiness, quality guide | Automated build passed; live endpoint checks not run |
| D-034 | Frozen scope and closed decision session | This PDF and `AGENTS.md`; no release-time scope expansion | Preserved; new requirements remain out of scope |

## Acceptance criteria

| Criterion | Frozen requirement | Implementation/evidence references | Status |
|---|---|---|---|
| CA-01 | An authenticated employee creates and reads only their own tickets | Ticket resource policy, `TicketControllerSecurityTests`, `TicketServiceTests`; manual scenario in `docs/api/ticket-management.md` | Automated coverage exists; disposable REST acceptance not run |
| CA-02 | Admin classifies and assigns to active compatible technician; invalid assignment is rejected | Ticket API, `PKG_TICKET_MANAGEMENT`, service tests, V3 SQL | Automated coverage exists; Oracle/API acceptance not run |
| CA-03 | Allowed transitions, reasoned reassignment/rejection and closure work; forbidden transitions fail | `TicketStateTests`, V3 package, issue-8 contract | Unit coverage exists; Oracle/API lifecycle acceptance not run |
| CA-04 | Daily job closes only eligible tickets after seven days and creates notifications | V4 Scheduler package/job and runbook | SQL defined; job not executed; acceptance outstanding |
| CA-05 | Technician deactivation/specialization change respects dependencies | Admin service tests, V5 package and admin contract | Automated coverage exists; Oracle execution not run |
| CA-06 | History preserves transitions/assignments/reasons; comments are immutable | V3 audit trigger, V6 comment package, API docs | Implemented; transactional Oracle checks not run |
| CA-07 | Gemini recommendations are validated, persistent, separate from official values; retries bounded and outage does not block core ticket operations | Analysis validator/facade/worker, ADR-005, mocked tests | Automated mocked coverage exists; live outage/Oracle scenario not run |
| CA-08 | Notifications are private, readable and markable as read | Notification services/tests, event-recipient mapping, API security | Automated coverage exists; live REST/Oracle check not run |
| CA-09 | Workload/reports are Oracle-calculated; runtime cannot directly change protected attributes | V4 views, runtime grants, privilege assertion scripts 03/04 | SQL/scripts exist; Oracle privilege/report execution not run |
| CA-10 | Eight diagrams and six patterns are coherent/documented; Oracle scripts are executable | `docs/uml/v2/`, design-pattern docs, SQL migrations | PlantUML renderer unavailable; Oracle scripts not executed; acceptance outstanding |
| CA-11 | Compose starts two services; CI/GHCR work; unit tests and manual scenarios are documented | `compose.yaml`, workflow, GHCR image, testing docs | Main CI, tests and GHCR publication passed; Compose runtime/manual scenarios not verified here |

## Release blockers

- CA-04, CA-06, CA-09 and CA-10 need Oracle-backed validation; CA-01-CA-08 and CA-11 still need the documented live acceptance checks where marked above.
- The eight UML v2 sources have not been rendered in this environment because no PlantUML renderer/JAR is installed. Do not claim render verification until all eight are rendered and reviewed.
- Local Maven verification in this workspace could not access the shared Maven artifact-cache lock; the issue #13 PR's GitHub Actions `clean verify` succeeded.
- `pom.xml` remains `0.0.1-SNAPSHOT`; changing to the release version, tagging, and publishing remain gated on acceptance evidence and required approval.

