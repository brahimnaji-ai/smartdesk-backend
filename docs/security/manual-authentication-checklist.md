# Manual authentication and authorization checks

Run these checks against a local deployment using test accounts for all three roles. The account must be created through the approved user-management flow.

## Login and CSRF

1. `GET /api/auth/csrf`; retain the returned `headerName` and `token`, plus the session cookie.
2. `POST /api/auth/login` with the cookie, CSRF header and a valid email/password. Confirm `200`, a `JSESSIONID` cookie, and the expected role and `mustChangePassword` value.
3. Repeat with a wrong password and an unknown email. Confirm the same generic `401` response and no authenticated session.
4. Repeat login without a CSRF header. Confirm `403`.
5. In HTTPS deployment, inspect `JSESSIONID` and confirm `Secure`, `HttpOnly`, and `SameSite=Lax`. In local HTTP, confirm `Secure` is controlled by `SMARTDESK_SESSION_COOKIE_SECURE`.

## First login and role access

1. Log in with a temporary password. Confirm `/api/auth/session` reports `mustChangePassword=true`.
2. Confirm the temporary-password session cannot access business routes.
3. Change the password with the CSRF header and current temporary password. Confirm the response reports `mustChangePassword=false`, then confirm the old password no longer authenticates and the new one does.
4. For each role, verify its matching `/api/{role}/**` route family and confirm other role families return `403`. Unmatched routes must remain denied.

## Logout and deactivation

1. `POST /api/auth/logout` with the session cookie and CSRF header. Confirm `204`, cookie deletion, and that the former session receives `401`.
2. Deactivate an account through the user-management operation. Confirm the service invokes session revocation after database success and that every session for the account receives `401` on its next request.

Never use production credentials in these checks.

