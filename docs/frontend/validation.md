# Web frontend

The React/TypeScript/Vite client uses the existing session and CSRF APIs. Business authorization and lifecycle decisions remain on the server.

## Build and run

Install Node.js 24 and Java 25. From the repository root in PowerShell run

```powershell
npm ci --prefix frontend
npm --prefix frontend test
npm --prefix frontend run build
.\mvnw.cmd clean verify
docker compose up --build --wait
```

Open http://localhost:8080/. Vite writes `frontend/dist`, which Maven copies into the application JAR under `BOOT-INF/classes/static`. Build output and `node_modules` are ignored by Git. Rebuild the frontend before packaging after changing client code. Use `./mvnw clean verify` on Linux/macOS.

For development with a running API on port 8080, run `npm --prefix frontend run dev` and open the URL Vite prints. Its proxy forwards `/api` to the local API. Production uses the Spring Boot origin directly.

## Browser validation

Use disposable local accounts and tickets. Never record passwords, cookies or CSRF tokens in screenshots or logs.

1. Open `/` anonymously. Confirm the sign-in form loads. Try incorrect credentials, then sign in with a temporary password. Confirm the password change screen blocks navigation until the password is changed.
2. Reload and confirm the session is restored. Sign out and confirm protected requests are denied. Check that browser storage contains no credentials or CSRF tokens.
3. As an employee, create a ticket, search and page through your tickets, open details, add a comment and inspect history. On resolved tickets, test rejection with a reason and acceptance on another resolved ticket. Verify another employee's ticket cannot be read directly.
4. As an administrator, classify an open ticket, assign an eligible technician, and reassign with a reason. Try an ineligible technician through the API and confirm the error is displayed.
5. As the assigned technician, start work, comment and resolve with a solution. Verify another technician cannot access the ticket and stale transitions show a conflict.
6. As an administrator, create each account role, change email and technician specialization, activate/deactivate accounts and reset a password. Confirm temporary passwords disappear on dismissal or navigation. Create, rename and deactivate/reactivate a category. Check duplicate and dependency conflicts and verify non-admin API requests are denied.
7. For each role, filter notifications by read status, page through results and mark an unread notification as read. Confirm another account cannot mark it read. Expire the session and confirm the UI returns to sign-in.
8. Inspect network requests for same-origin `/api` URLs and CSRF headers on writes. Remove the CSRF header from a manual request and confirm rejection. Check the packaged application at `/` and verify protected API routes require authentication.

These checks require a running Oracle-backed deployment. Automated client tests cover CSRF handling, failed writes and session expiry.
