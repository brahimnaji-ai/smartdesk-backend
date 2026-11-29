# SmartDesk — Package Structure

**Version:** 1.1  
**Reference:** Cahier des charges v2.0 — Section 10, D-026

## 1. Organization

SmartDesk is a Maven-based monolithic backend organized by business feature, with internal layers introduced when necessary.

## 2. Target Package Structure

```text
ai.brahim.smartdesk/
├── SmartdeskApplication.java
├── ticket/
├── user/
├── category/
├── analysis/
├── notification/
├── reporting/
├── security/
└── shared/
```

## 3. Module Responsibilities

| Module | Responsibility |
|---|---|
| `ticket` | Ticket management, lifecycle, assignment, comments and history |
| `user` | Account management and technician specialization |
| `category` | Category management |
| `analysis` | AI analysis, Gemini integration and persistent processing |
| `notification` | Internal notification creation and management |
| `reporting` | Statistics, reports and technician workload |
| `security` | Session authentication, RBAC and resource authorization |
| `shared` | Common exceptions and reusable components |

## 4. Internal Layers

Each feature introduces the following packages where necessary:

```text
ticket/
├── controller/
├── service/
├── domain/
└── repository/
```

| Layer | Responsibility |
|---|---|
| `controller` | REST endpoints and request validation |
| `service` | Use-case orchestration and transaction management |
| `domain` | Business models, rules and Design Patterns |
| `repository` | JPA persistence and JDBC access |

## 5. Dependency Rules

- Controllers must not access repositories directly.
- Services coordinate business operations and transactions.
- Domain logic must remain independent of HTTP and external providers.
- Circular dependencies between modules are prohibited.
- External integrations must be isolated behind explicit contracts.
- Oracle performs authoritative transactional validations.

## 6. Persistence Rules

- Use Spring Data JPA for reads and ordinary persistence.
- Use Spring JDBC for protected PL/SQL operations and specific reports.
- Coordinate JPA and JDBC through the same application datasource.
- Synchronize the JPA persistence context after PL/SQL modifications.
- Translate Oracle errors into explicit business exceptions.

## 7. Implementation Rules

- Create packages only when required.
- Organize Design Patterns inside their respective features.
- Do not create a global `patterns` package.
- Mirror production packages in the test directory.
- Do not introduce unapproved modules or dependencies.
- Respect the frozen functional and architectural specifications.

## 8. References

- Cahier des charges v2.0 — Sections 07, 09 and 10.
- D-020 — Java / PL/SQL responsibilities.
- D-023 — Spring Data JPA and Spring JDBC.
- D-026 — Feature-oriented architecture.
