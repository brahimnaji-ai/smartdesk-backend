---
name: Agent Task
about: A bounded, implementation-ready task for Codex
title: "[Implementation] "
labels: "agent:ready"
assignees: ""
---

## Objective

Describe one concrete outcome and keep it to one bounded implementation slice. The original seven-day backend issue plan is complete; approved follow-up work may cover the D-035 frontend scope.

## Context and requirement references

- Cahier des charges: section / requirement / decision (for example, `D-020`).
- Approved additive scope decision, when applicable: `docs/architecture/adr-007-approved-web-frontend.md` (`D-035`).
- Related docs or UML: `docs/...`
- Related issue(s): `#...` or `None`

## Implementation tasks

- [ ] ...
- [ ] ...

## Technical constraints

- Follow `AGENTS.md`, frozen D-001–D-034, and any explicitly approved additive decision such as D-035; preserve the modular monolith and approved stack.
- Respect applicable architecture, database, security, and coding rules from the references above.
- Do not expand scope beyond the referenced approved decisions, add unapproved dependencies, or modify unrelated files.

## Dependencies

- Required issue(s) or prerequisite(s), with status: `#...` / `None`

## Out of scope

- Explicit exclusions for this issue.

## Acceptance criteria

- [ ] Observable, testable completion conditions.
- [ ] Relevant tests and documentation are updated.

## Validation commands

- Windows: `.\mvnw.cmd clean verify`
- Linux/macOS: `./mvnw clean verify`
- Frontend issues: include the documented frontend install/build command when a frontend package exists.
- Additional or manual Oracle / REST checks, if applicable: `...`

## Deliverables

- Code and relevant tests.
- Documentation or migration updates, if required.
- Validation results and any unexecuted checks or known limitations.
