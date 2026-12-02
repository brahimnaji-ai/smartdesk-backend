# SmartDesk backend

SmartDesk is a Java 25 Spring Boot modular monolith for internal IT incident management, built against the frozen cahier des charges v2.0.

## Start and validate

See [local development](docs/deployment/local-development.md) for Oracle 26ai Free, Docker Compose, local credentials, readiness, GHCR pulls, and manual deployment.

Run application verification with `./mvnw clean verify` (Linux/macOS) or `./mvnw.cmd clean verify` (Windows). The CI workflow runs `clean verify` on pull requests and pushes to `main`; a successful push to `main` publishes the verified API image to GHCR using the full commit SHA.

## Project documentation

- [Architecture and package structure](docs/architecture/overview.md)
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
