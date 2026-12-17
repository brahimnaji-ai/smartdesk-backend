# SmartDesk - Architecture Overview

**Version:** 1.2
**Reference:** Cahier des charges v2.0 - D-001 to D-034, with additive D-035 in [ADR-007](adr-007-approved-web-frontend.md)

## 1. Architecture Style

SmartDesk is an internal IT incident-management system. Its backend is a modular-monolithic REST application organized by business feature. An approved React web frontend is built as static assets and served by the Spring Boot application from the same origin; it does not introduce a second backend.

The system manages internal IT incidents within a single organization.

## 2. Technology Stack

| Technology | Responsibility |
|---|---|
| Java 25 | Programming language |
| Spring Boot | Application framework |
| Maven | Build and dependency management |
| Spring Security | Session authentication and authorization |
| Spring Data JPA | Ordinary persistence and queries |
| Spring JDBC | Protected PL/SQL operations and reporting |
| Spring AI | AI integration |
| Gemini API | Incident analysis |
| Oracle AI Database 26ai Free | Database and transactional business operations |
| Flyway | Database migrations |
| Spring Boot Actuator | Health checks and metrics |
| OpenAPI / Swagger UI | API documentation and demonstration |
| Docker Compose | Container orchestration |
| GitHub Actions | Continuous integration |
| GHCR | Container image distribution |
| React, TypeScript, Vite | Approved browser UI and frontend build (D-035) |
| Node.js and npm | Frontend development and build tooling; not a production runtime service |

## 3. Deployment Architecture

```text
Browser UI / Swagger UI / Postman
         |
      REST API
         |
  smartdesk-api ������ HTTPS ������ Gemini API
         |
     JDBC / PL/SQL
         |
     oracle-db
         |
  Persistent Volume
```

- Exactly two application infrastructure containers.
- The browser UI is packaged in the Spring Boot artifact; no separate frontend runtime container is added.
- Vite development mode may proxy API calls to Spring Boot. Production UI and API use the same origin.
- Private Docker network for backend-to-database communication.
- Gemini remains an external service.
- Oracle data is stored in a persistent volume.

## 4. Architectural Organization

Business features:

- `ticket`
- `user`
- `category`
- `analysis`
- `notification`
- `reporting`
- `security`
- `shared`

The web client is maintained separately under `frontend/`. It presents existing workflows and does not own domain rules or persistence.

Internal layers are introduced according to feature requirements: controller, service, domain and repository.

Circular dependencies are prohibited.

## 5. Java and Oracle Responsibilities

### Java

- REST API and request validation.
- Authentication and resource-level authorization.
- Use-case orchestration and transaction management.
- GoF Design Patterns.
- AI analysis and persistent worker processing.
- Application-side notifications.

### Oracle

- Data integrity and persistence.
- Authoritative transactional validations.
- Protected business operations through PL/SQL.
- Ticket history through triggers.
- Automatic closure through DBMS_SCHEDULER.
- Automatic closure notifications.
- Oracle Scheduler remains the sole source of automatic-closure notifications; Java observers persist other notifications in the ticket operation's transaction (ADR-006).
- Workload calculations and reporting.

## 6. Security

- Server-side sessions.
- BCrypt password hashing.
- Role-based and resource-level authorization.
- CSRF protection.
- Secure cookie configuration.
- Session invalidation on logout and account deactivation.
- Restricted Oracle runtime account.
- Secrets excluded from Git.
- HTTPS in production.
- Same-origin browser requests use the existing session cookie and Spring Security CSRF token.
- Do not persist passwords, session identifiers, or CSRF tokens in browser storage; backend authorization remains authoritative.

## 7. AI Integration

- Gemini is isolated behind the TicketAnalyzer interface.
- AI analysis is asynchronous and persistent.
- Maximum three attempts for temporary failures.
- Gemini calls occur outside Oracle transactions.
- Recommendations remain separate from official business decisions.
- AI unavailability must not block ticket management.

## 8. Quality and Delivery

- JUnit and Mockito unit tests.
- Manual Oracle SQL and PL/SQL tests.
- Manual REST API and security tests.
- SLF4J and Logback logging.
- Actuator health checks and metrics.
- Docker health checks.
- GitHub Actions build, test and package pipeline.
- GHCR image publication after successful CI on main.
- Manual deployment through Docker Compose.

## 9. Scope Limitations

- The only approved UI is the role-aware React/TypeScript/Vite frontend bounded by additive D-035; no other frontend application or separate frontend runtime service is in scope.
- No microservices.
- No multi-tenancy.
- No RAG or autonomous AI agents.
- No Redis, message broker or Keycloak.
- No email or WebSocket notifications.
- No Kubernetes or mandatory cloud deployment.

## 10. Architectural References

- `docs/specifications/`
- `docs/architecture/package-structure.md`
- `docs/architecture/design-patterns.md`
- `docs/database/schema.md`
- `docs/uml/`
- [ADR-007: Approved Web Frontend Scope Extension](adr-007-approved-web-frontend.md)

The frozen cahier des charges is authoritative for D-001–D-034. ADR-007 is the accepted addendum for D-035 and governs only the approved frontend scope.

Unresolved design decisions must be validated before implementation. Coding agents must not independently extend the project scope.
