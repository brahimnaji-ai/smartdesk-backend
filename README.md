# SmartDesk backend

SmartDesk is a Java 25 Spring Boot modular monolith for internal IT incident management, built against the frozen cahier des charges v2.0. The React/TypeScript/Vite web frontend is covered by additive decision D-035. See [ADR-007](docs/architecture/adr-007-approved-web-frontend.md).

## Start and validate

See [local development](docs/deployment/local-development.md) for Oracle 26ai Free, Docker Compose, local credentials, readiness, GHCR pulls, and manual deployment. The [frontend guide](docs/frontend/validation.md) covers the build and browser checks.

Run `npm ci --prefix frontend`, `npm --prefix frontend test`, and `npm --prefix frontend run build`, then `./mvnw clean verify` (Linux/macOS) or `./mvnw.cmd clean verify` (Windows). CI builds the frontend before Maven and publishes the verified image on successful pushes to `main`.

## Project documentation

- [Architecture and package structure](docs/architecture/overview.md)
- [Approved frontend scope extension (ADR-007)](docs/architecture/adr-007-approved-web-frontend.md)
- [Database schema and Oracle contracts](docs/database/schema.md)
- [API: tickets](docs/api/ticket-management.md) and [administration](docs/api/admin-management.md)
- [Security manual checks](docs/security/manual-authentication-checklist.md)
- [AI analysis worker](docs/ai/analysis-worker.md)
- [Oracle administration and backup exercises](docs/database/administration-exercises.md)
- [UML v2 diagrams and current validation status](docs/uml/v2/README.md)
- [Decision and acceptance traceability](docs/traceability/decision-acceptance-matrix.md)
- [v1.0.0 release readiness](docs/release/1.0.0-readiness.md)

## Readiness

CI verification and GHCR publication have passed. Oracle runtime/backup exercises, live REST acceptance, and UML rendering remain environment-dependent checks; their current status is recorded in the linked evidence and release-readiness documents. No v1.0.0 release is published.
