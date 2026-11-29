---
name: Agent Task
about: A bounded, implementation-ready task for Codex
title: "[Implementation] "
labels: "agent:ready"
assignees: ""
---

## Objective

Describe one concrete outcome. Keep this issue to one bounded implementation slice in the seven-day, approximately 14-issue plan.

## Context and requirement references

- Cahier des charges: section / requirement / decision (for example, `D-020`).
- Related docs or UML: `docs/...`
- Related issue(s): `#...` or `None`

## Implementation tasks

- [ ] ...
- [ ] ...

## Technical constraints

- Follow `AGENTS.md` and the frozen specification; preserve the modular monolith and approved stack.
- Respect applicable architecture, database, security, and coding rules from the references above.
- Do not expand scope, add unapproved dependencies, or modify unrelated files.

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
- Additional or manual Oracle / REST checks, if applicable: `...`

## Deliverables

- Code and relevant tests.
- Documentation or migration updates, if required.
- Validation results and any unexecuted checks or known limitations.
