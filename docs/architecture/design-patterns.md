# SmartDesk — Design Patterns

**Version:** 1.1  
**Reference:** Cahier des charges v2.0 — Section 07, D-022

## 1. Selected GoF Design Patterns

| Category | Pattern | Responsibility |
|---|---|---|
| Creational | Builder | AI request construction |
| Creational | Factory Method | Event-specific notification creation |
| Structural | Adapter | Gemini integration |
| Structural | Facade | AI analysis orchestration |
| Behavioral | State | Ticket lifecycle management |
| Behavioral | Observer | Application event handling |

## 2. Implementation Contracts

### Builder

- Construct AI requests containing context, instructions and expected response format.

### Factory Method

- Create event-specific notifications through specialized creators.
- Respect the GoF Factory Method definition.
- Do not replace the pattern with a simple switch statement.

### Adapter

- Isolate Gemini behind the `TicketAnalyzer` interface.
- Prevent provider-specific implementation details from leaking into business logic.

### Facade

- Simplify AI request construction, execution, response validation and persistence.

### State

- Encapsulate operations and behaviors specific to each ticket state.
- Enforce the validated ticket lifecycle.
- Preserve authoritative Oracle transactional validations.

### Observer

- React to ticket creation and lifecycle events.
- Trigger AI analysis and notification-related processing.
- Preserve the transactional requirements defined in the specification.

## 3. Implementation Rules

- All six patterns must be explicitly identifiable in the class diagram, Java implementation and tests.
- Framework mechanisms alone are insufficient to demonstrate a pattern.
- Organize pattern implementations within their respective feature packages.
- Do not create a global `patterns` package.
- Do not introduce additional patterns without justification.
- Respect the Java and PL/SQL responsibility boundaries.

## 4. References

- Cahier des charges v2.0 — Sections 06, 07, 09 and 10.
- Decision D-022 — Selected GoF Design Patterns.
- Decision D-020 — Java / PL/SQL responsibilities.
- Decision D-026 — Feature-oriented architecture.
