# ADR-007: Approved Web Frontend Scope Extension

- **Status:** Accepted
- **Date:** 2026-12-10
- **Related specification:** Cahier des charges v2.0, decisions D-001–D-034
- **Related issue:** #29

## Context

The frozen SmartDesk specification defines a backend-only application (D-032), and the original repository instructions exclude a graphical frontend. The project owner has approved a small web interface to expose the existing SmartDesk incident-management services. The frontend must not change backend business rules or the frozen D-001–D-034 requirements.

## Decision

Add an **additive decision D-035** for a role-aware web frontend, using React, TypeScript, and Vite. Keep the original Cahier des charges v2.0 unchanged; this ADR records the approved extension without rewriting or superseding D-001–D-034.

The frontend may expose these existing workflows:

- **Employee:** create and view own tickets, comment, inspect ticket history, and accept or reject a resolution.
- **Technician:** view assigned tickets, comment, start work, and submit a resolution.
- **Administrator:** view tickets, classify, assign and reassign; manage accounts and categories using the existing administrator APIs.
- **All roles:** view their in-app notifications and mark them as read.
- **All roles:** sign in/out and change a temporary password through the existing session authentication API.

The Java Spring Boot application remains the single modular-monolith backend and serves the built frontend assets from the same origin as the REST API. The Oracle service remains separate. Docker Compose continues to run exactly the existing API and Oracle services; there is no separate frontend runtime service.

## Security and API boundaries

- The frontend calls the existing REST API using relative same-origin `/api` URLs and the server-side session cookie.
- Fetch and submit the CSRF token required by Spring Security for unsafe methods. Do not disable CSRF.
- Do not persist passwords, session identifiers, or CSRF tokens in browser storage or logs.
- Frontend route visibility is a usability feature only. Spring Security and backend services remain authoritative for role, ownership, assignment, and lifecycle checks.
- The frontend must treat AI output as an advisory recommendation; it cannot make authoritative category, priority, assignment, or lifecycle decisions.
- Do not add business endpoints, database changes, new notification channels, or business rules as part of this UI scope.

## Constraints

- Approved frontend stack: React, TypeScript, and Vite.
- Any additional frontend dependency or runtime technology requires a separate explicit approval.
- The built UI must be included in the packaged Spring Boot artifact and must not add a third runtime container or require CORS.
- Existing Java 25, Spring Boot, Oracle, session-security, CI, and GHCR requirements continue to apply.

## Consequences

- Building the application will require the documented Node.js/npm toolchain in addition to the existing Java/Maven toolchain.
- The frontend build must run before packaging the Spring Boot JAR and in CI.
- Local development may use the Vite development server with an API proxy; the production browser experience remains same-origin through Spring Boot.
- Existing D-001–D-034 decisions and backend acceptance criteria remain unchanged. D-035 extends only the presentation and delivery scope described above.

## Approval

The project owner approved the frontend design and this scope extension on 2026-12-10.
