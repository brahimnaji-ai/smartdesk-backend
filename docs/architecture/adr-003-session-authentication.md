# ADR-003: Session authentication and password policy

**Status:** Accepted for issue #5 implementation  
**Date:** 2026-12-01

## Context

The frozen specification requires server-side sessions, BCrypt, RBAC, CSRF, first-login password change, and session invalidation after logout or account deactivation. It does not define password length limits, cookie SameSite behavior, or the Java-to-deactivation integration point. `SMARTDESK_APP` has column-level permission to update only `PASSWORD_HASH` and `MUST_CHANGE_PASSWORD` for personal password changes.

## Decisions

1. Use Spring Security form-independent JSON login at `/api/auth/login`, server-side `HttpSession`, explicit `SecurityContextRepository` saves, session ID rotation on login, and CSRF-protected logout.
2. Use BCrypt's default strength. Require at least 12 characters and at most 72 UTF-8 bytes to avoid BCrypt truncation. Reject a new password equal to the current password. These are proposed application policy limits because the specification is silent.
3. Normalize login email with trim and lowercase using `Locale.ROOT`, matching the schema's normalized-email rule.
4. First-login credentials receive only `PASSWORD_CHANGE_REQUIRED`; all business route access remains denied until the user changes the password. Session, password-change and logout endpoints remain available.
5. Configure cookies as HttpOnly and SameSite=Lax. Enable Secure through `SMARTDESK_SESSION_COOKIE_SECURE=true` for HTTPS deployments; local HTTP development defaults to false.
6. Expose `SessionRevocationService.invalidateSessionsForUser(userId)`. Issue #6 must invoke it only after the Oracle deactivation package succeeds. The service expires all registered sessions, and Spring Security rejects them on their next request. Account management and its wiring remain out of scope for issue #5.
7. Define role route families for ADMIN, TECHNICIAN and EMPLOYEE, and deny every other route by default. Resource ownership and assignment checks must be added inside the corresponding feature services when those features are implemented; route roles alone do not authorize individual records.

## Consequences

- Password policy is explicit and covered by tests; the product owner can change it in a later issue if needed.
- Deactivation revocation is implemented as an integration hook, but takes effect only after issue #6 calls it following a successful database operation.
- `SMARTDESK_APP` performs a narrowly authorized JDBC update for personal password changes; account creation and administrative changes continue through `PKG_USER_MANAGEMENT`.
- No password, session identifier, cookie or credential is logged.

