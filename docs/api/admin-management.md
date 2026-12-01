# Administrator management API

All routes require an authenticated `ADMIN` session and a valid CSRF token for state-changing requests. No public sign-up or physical deletion endpoint exists.

## Accounts

| Method and path | Behavior |
|---|---|
| `GET /api/admin/users` | List accounts, status, role, first-login flag and optional specialization ID. |
| `GET /api/admin/users/{userId}` | Read one account. |
| `POST /api/admin/users` | Create an account with `email`, `role`, and optional `specializationCategoryId`. Technician specialization is required; other roles must omit it. Returns the generated temporary password once. |
| `PATCH /api/admin/users/{userId}` | Change the normalized email. Role is immutable. |
| `PUT /api/admin/users/{userId}/specialization` | Change technician specialization through `PKG_USER_MANAGEMENT`; rejected if assigned non-closed tickets exist or the category is inactive. |
| `POST /api/admin/users/{userId}/activate` | Reactivate an account through `PKG_ACCOUNT_ADMIN_MANAGEMENT`. |
| `POST /api/admin/users/{userId}/deactivate` | Deactivate an account through `PKG_USER_MANAGEMENT`, then expire sessions after commit. Employee deactivation returns `409 EMPLOYEE_DEACTIVATION_UNRESOLVED`. |
| `POST /api/admin/users/{userId}/password-reset` | Set a random temporary BCrypt credential, require first-login change, and expire existing sessions. Returns the temporary password once. |

## Categories

| Method and path | Behavior |
|---|---|
| `GET /api/admin/categories` | List categories and activation status. |
| `GET /api/admin/categories/{categoryId}` | Read one category. |
| `POST /api/admin/categories` | Create a category with a unique uppercase code and display name. |
| `PUT /api/admin/categories/{categoryId}` | Rename its display name; code remains stable. |
| `POST /api/admin/categories/{categoryId}/activate` | Activate through `PKG_CATEGORY_ADMIN_MANAGEMENT`. |
| `POST /api/admin/categories/{categoryId}/deactivate` | Dependency-check and deactivate through `PKG_CATEGORY_MANAGEMENT`. |

Oracle business errors are returned as sanitized `code`, `message`, and `timestamp`; raw SQL and database messages are not exposed. Duplicate values and dependency conflicts return `409`; missing records return `404`; unauthorized actors return `403`.

## Manual validation

1. Log in as an administrator and carry the CSRF token and `JSESSIONID` for each write request.
2. Create an employee and a technician. Confirm emails are stored lowercase, only the technician has a specialization, and each response includes a temporary password once with `mustChangePassword=true`.
3. Try duplicate email, technician without a specialization, employee with a specialization, and an inactive technician category. Confirm the request fails without creating a user.
4. Change an email and technician specialization. Confirm duplicate emails and specializations with non-closed assigned tickets fail.
5. Confirm employee deactivation returns `409 EMPLOYEE_DEACTIVATION_UNRESOLVED`. Confirm technician deactivation fails while non-closed assigned tickets exist and revokes the technician's sessions after successful deactivation commits.
6. Create, rename, deactivate and reactivate a category. Confirm deactivation fails when active technicians or non-closed tickets reference it.
7. Reset a password. Confirm the new temporary password is returned only in the response, the next login requires a password change, and prior sessions are rejected.
8. Repeat administrator writes as an employee and an unauthenticated caller; expect `403` and `401` respectively. Repeat a write without CSRF; expect `403`.

Run the Oracle negative cases and two-session lock races from [`../database/issue-6-admin-contract.md`](../database/issue-6-admin-contract.md) against a disposable Oracle 26ai PDB.

