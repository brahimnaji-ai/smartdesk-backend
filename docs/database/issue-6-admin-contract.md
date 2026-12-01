# Issue #6 account and category PL/SQL contract

Migration: `V5__admin_account_and_category_management.sql`. It adds no tables, leaves V1-V4 immutable, and grants `SMARTDESK_APP` only `EXECUTE` on the added packages. Procedures do not commit; callers use the shared Spring transaction.

## Procedures

| Package procedure | Responsibility |
|---|---|
| `PKG_USER_MANAGEMENT.CREATE_USER` | Existing V3 procedure; validates one role, technician-only specialization and an active category; normalizes email; inserts a user with the database first-login default. |
| `PKG_USER_MANAGEMENT.CHANGE_SPECIALIZATION` | Existing V3 procedure; requires an active category and technician with no non-closed assigned ticket; locks/revalidates dependencies. |
| `PKG_USER_MANAGEMENT.DEACTIVATE_USER` | Existing V3 procedure body preserved in V5; checks technician workload under lock and rejects all employee deactivation with `ORA-20023 EMPLOYEE_DEACTIVATION_UNRESOLVED`. |
| `PKG_ACCOUNT_ADMIN_MANAGEMENT.ACTIVATE_USER` | V5 procedure; locks an existing technician's specialization category before actor/target users, validates active admin and active specialization, then activates the account. |
| `PKG_ACCOUNT_ADMIN_MANAGEMENT.UPDATE_USER_EMAIL` | V5 procedure; validates active admin, locks actor and target in ascending order, stores normalized lowercase email, and maps duplicate email to `ORA-20019`. |
| `PKG_CATEGORY_ADMIN_MANAGEMENT.ACTIVATE_CATEGORY` | V5 procedure; locks category then actor, validates active admin, then activates the category. |
| `PKG_CATEGORY_MANAGEMENT.DEACTIVATE_CATEGORY` | Existing V3 procedure; checks active technician and non-closed ticket dependencies under lock. |

Category insert and display-name update use the existing column-level grants (`INSERT(code,name)`, `UPDATE(name)`). Category code and user role are stable after creation. Password reset uses the existing password-column update grant and BCrypt; it sets `MUST_CHANGE_PASSWORD='Y'` and expires existing sessions after commit.

## Error identifiers

| Oracle code | API code | Meaning |
|---|---|---|
| `-20002` | `ACTOR_NOT_AUTHORIZED` | Caller is not an active administrator. |
| `-20006` | `CATEGORY_INACTIVE` | Technician specialization points to inactive category. |
| `-20009` | `DEPENDENCIES_EXIST` | Open work or active technicians still depend on the target. |
| `-20011` | `USER_NOT_FOUND` | User does not exist. |
| `-20012` | `CATEGORY_NOT_FOUND` | Category does not exist. |
| `-20013` | `RESOURCE_BUSY` | Ordered row lock exceeded the configured wait. |
| `-20018` | `INVALID_ROLE_SPECIALIZATION` | Invalid role/specialization combination. |
| `-20019` | `DUPLICATE_EMAIL_OR_CATEGORY_CODE` | Email or category code already exists. |
| `-20020` | `CATEGORY_ALREADY_INACTIVE` | Category is already inactive. |
| `-20023` | `EMPLOYEE_DEACTIVATION_UNRESOLVED` | Employee deactivation awaits a human policy decision. |

See [`../api/admin-management.md`](../api/admin-management.md) for REST routes and [`../architecture/adr-004-admin-account-and-category-management.md`](../architecture/adr-004-admin-account-and-category-management.md) for decisions and limits.

