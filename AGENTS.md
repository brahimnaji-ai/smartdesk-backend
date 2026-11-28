# AGENTS.md — SmartDesk

## 1. Project Context

SmartDesk is an academic IT incident management backend combining UML2, GoF Design Patterns, Oracle administration, PL/SQL and AI integration.

The project scope is frozen according to decisions D-001 through D-034.

## 2. Source of Truth

Read the relevant documentation before implementing any issue:

- `docs/specifications/` — Authoritative requirements.
- `docs/architecture/overview.md` — Technical architecture.
- `docs/architecture/package-structure.md` — Package organization.
- `docs/architecture/design-patterns.md` — GoF patterns.
- `docs/database/schema.md` — Database requirements.
- `docs/uml/v2/` — Current UML design.

The cahier des charges takes precedence over derived documentation.

If requirements conflict or essential design decisions remain unresolved, report the blocker instead of inventing requirements.

## 3. Technology Stack

- Java 25
- Spring Boot
- Maven Wrapper
- Spring Security
- Spring Data JPA
- Spring JDBC
- Spring AI with Gemini
- Oracle AI Database 26ai Free
- Flyway
- Docker Compose
- JUnit and Mockito
- GitHub Actions and GHCR

Do not introduce additional dependencies or technologies without approval.

## 4. Architecture Rules

- Maintain a single modular monolithic backend.
- Organize code by feature: `ticket`, `user`, `category`, `analysis`, `notification`, `reporting`, `security`, `shared`.
- Follow SOLID and separation of concerns.
- Avoid circular dependencies.
- Keep controllers independent of repositories.
- Do not introduce unnecessary abstractions.
- Implement only the scope of the assigned issue.

## 5. Design Patterns

Respect the six validated GoF patterns:

- Builder — AI request construction.
- Factory Method — Notification creation.
- Adapter — Gemini integration through `TicketAnalyzer`.
- Facade — AI analysis orchestration.
- State — Ticket lifecycle.
- Observer — Application event handling.

Do not create a global patterns package.

## 6. Database Rules

- Oracle is authoritative for protected transactional operations.
- Use JPA for ordinary persistence and reads.
- Use JDBC for protected PL/SQL operations and specific reports.
- Use Flyway for schema migrations.
- Never modify an already applied migration.
- Use Hibernate `ddl-auto: validate`.
- Coordinate JPA and JDBC transactions.
- Synchronize the JPA persistence context after PL/SQL modifications.
- Preserve the separation between `SMARTDESK_OWNER` and `SMARTDESK_APP`.
- Never bypass protected database operations.

## 7. Security Rules

- Use server-side sessions, BCrypt and RBAC.
- Enforce resource-level authorization.
- Keep CSRF protection enabled.
- Never commit credentials, API keys or secrets.
- Never expose sensitive information in logs.
- Treat Gemini output as untrusted recommendations.
- Never allow AI to make authoritative business decisions.

## 8. Coding Conventions

- Use English for code, identifiers and commit messages.
- Use explicit, meaningful names.
- Prefer constructor injection.
- Avoid field injection.
- Validate API inputs.
- Use explicit business exceptions.
- Keep methods focused and maintainable.
- Preserve existing public contracts unless the issue requires changes.

## 9. Issue Execution Workflow

For every assigned issue:

1. Read the issue and relevant documentation.
2. Inspect existing code and tests.
3. Identify dependencies and blockers.
4. Define a minimal implementation plan.
5. Implement the requested changes.
6. Add or update relevant tests.
7. Execute validation commands.
8. Review changes against acceptance criteria.
9. Report implementation results and limitations.

Do not perform unrelated refactoring or implement future issues.

## 10. Testing

Run the appropriate Maven Wrapper command:

Linux:

`./mvnw clean verify`

Windows:

`.\mvnw.cmd clean verify`

- Add unit tests for new business behavior.
- Test valid and invalid scenarios.
- Mock external AI integrations.
- Never execute real Gemini requests in CI.
- Document required manual Oracle and REST API tests.
- Never claim that unexecuted tests have passed.

## 11. Git Conventions

Use Conventional Commits:

- `feat:` New functionality.
- `fix:` Bug correction.
- `refactor:` Internal restructuring.
- `test:` Tests.
- `docs:` Documentation.
- `chore:` Maintenance.
- `ci:` Continuous integration.

Keep changes focused on the assigned issue.

## 12. Definition of Done

An issue is complete when:

- All acceptance criteria are satisfied.
- Implementation respects the frozen specification.
- Architecture and security rules are respected.
- Relevant tests are implemented and executed.
- Documentation is updated where necessary.
- No unrelated changes are introduced.
- Remaining limitations and unexecuted validations are reported.

## 13. Restrictions

Do not introduce microservices, RAG, autonomous application agents, Redis, message brokers, Keycloak, graphical frontends, WebSockets, email delivery or Kubernetes.

Do not expand the frozen project scope without explicit approval.
