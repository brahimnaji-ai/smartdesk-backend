# ADR-004: Administrator account and category management

**Status:** Accepted for issue #6 implementation  
**Date:** 2026-12-01

## Context

Issue #6 requires user/category management through the restricted `SMARTDESK_APP` account. The existing V3 package contract supports account creation, technician specialization changes, technician dependency-checked deactivation, and category dependency-checked deactivation. It does not expose account activation, email updates, or category activation. Runtime grants allow category create/rename and password-column updates, but not direct changes to account identity/active status or category active status.

The frozen specification leaves employee deactivation and role changes undefined. User/category rows must be retained; role-specialization consistency and active-category constraints must remain authoritative in Oracle.

## Decisions

1. Preserve V1-V4 migrations. Add V5 package procedures for user activation/email updates and category activation; retain `PKG_USER_MANAGEMENT` creation/specialization contracts and `PKG_CATEGORY_MANAGEMENT.DEACTIVATE_CATEGORY`. No tables or direct protected DML grants are added.
2. Extend the `PKG_USER_MANAGEMENT` body in V5 to reject employee deactivation with `EMPLOYEE_DEACTIVATION_UNRESOLVED` until the human policy decision is approved. Technician deactivation remains governed by the existing non-closed-ticket lock/check. No emergency suspension path is added.
3. Account role is immutable after creation. The supported general account modification is email change; technician specialization has its dedicated guarded operation. Do not add a role-change API without a validated requirement.
4. Category code is a stable uppercase identifier; administrators can create a code and rename only its display name. Creation and rename use the existing column-level JPA grants. Activation and dependency-checked deactivation use definer-rights packages.
5. Account creation and password reset generate a cryptographically random temporary password, store only its BCrypt hash, set/retain `must_change_password='Y'`, and return the temporary password once in the administrator's HTTPS response. No email or other delivery channel is introduced. Password reset expires existing sessions after transaction commit.
6. User deactivation calls the existing PL/SQL operation and expires target sessions only after the operation commits. Oracle package error identifiers are translated into sanitized HTTP error bodies.

## Consequences

- Employee deactivation is deliberately blocked at both the REST service and Oracle package boundary; resolving it requires a human policy decision.
- There is no role change, physical deletion, or emergency override.
- V5 adds package procedures only; the approved seven-table schema and restricted account model remain unchanged.
- Temporary passwords are sensitive one-time response values. Clients and servers must not log them, and administrators must relay them securely outside SmartDesk.

