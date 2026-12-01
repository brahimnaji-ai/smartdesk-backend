# Issue #3 PL/SQL and Java error contract

## Responsibilities

- `PKG_TICKET_MANAGEMENT` is the only runtime path for assignment, reassignment, work start, resolution, rejection and employee acceptance/closure. The employee owner is the only actor permitted to reject or accept a resolution; the assigned active technician starts and resolves; an active administrator assigns or reassigns.
- `PKG_USER_MANAGEMENT` validates account role and specialization on creation. It rejects technician deactivation or specialization changes while non-closed tickets are assigned. `PKG_CATEGORY_MANAGEMENT` rejects category deactivation while active technicians or non-closed tickets reference the category.
- `TRG_TICKET_HISTORY_AUDIT` records ticket creation and actual status, assignment, category or priority changes. It is an ordinary row trigger: history writes roll back with the ticket mutation. APP has no history DML grant.
- The package procedures never commit. Invoke them inside the caller's Spring transaction and clear the JPA persistence context after successful PL/SQL mutations.
- Ticket creation remains ordinary JPA persistence. The trigger attributes creation to the ticket owner; all protected lifecycle changes set the trusted session audit context inside the definer-rights package immediately before DML.
- Manual close means employee acceptance of a resolved ticket (`RESOLUTION_ACCEPTED`). Administrative override or closure from another state is not allowed by the frozen lifecycle.

## Oracle error mapping

The stable identifier is the token after the Oracle error number. Java JDBC translation should inspect `SQLException.getErrorCode()` (Oracle vendor number) and map these values to `SmartdeskBusinessError`; do not parse localized message text.

| Oracle error | Application identifier | Meaning |
|---|---|---|
| `ORA-20001` | `INVALID_TRANSITION` | Operation is not allowed from the locked current state. |
| `ORA-20002` | `ACTOR_NOT_AUTHORIZED` | Actor is inactive or lacks the required role/ownership. |
| `ORA-20003` | `TECHNICIAN_NOT_ELIGIBLE` | Technician inactive, wrong role, or specialization mismatch. |
| `ORA-20004` | `REASON_REQUIRED` | Reassignment/rejection reason is absent or blank. |
| `ORA-20005` | `SOLUTION_REQUIRED` | Resolution solution is absent or empty. |
| `ORA-20006` | `CATEGORY_INACTIVE` | Category is inactive. |
| `ORA-20009` | `DEPENDENCIES_EXIST` | Open work or active technicians still depend on the entity. |
| `ORA-20010` | `TICKET_NOT_FOUND` | Ticket does not exist. |
| `ORA-20011` | `USER_NOT_FOUND` | User does not exist. |
| `ORA-20012` | `CATEGORY_NOT_FOUND` | Category does not exist. |
| `ORA-20013` | `RESOURCE_BUSY` | A row lock was not acquired within five seconds; retry the entire transaction if appropriate. |
| `ORA-20014` | `INVALID_AUDIT_CONTEXT_ID` | Correlation ID is not a UUID. |
| `ORA-20015` | `INVALID_PRIORITY` | Priority is outside the approved vocabulary. |
| `ORA-20016` | `REASON_TOO_LONG` | Reason exceeds 1,000 characters. |
| `ORA-20017` | `SAME_TECHNICIAN` | Reassignment selected the current technician. |
| `ORA-20018` | `INVALID_ROLE_SPECIALIZATION` | Role/specialization combination is invalid. |
| `ORA-20019` | `EMAIL_ALREADY_EXISTS` | Normalized email is already registered. |
| `ORA-20020` | `CATEGORY_ALREADY_INACTIVE` | Category is already inactive. |
| `ORA-20021` | `AUDIT_CONTEXT_REQUIRED` | Protected ticket mutation did not originate in an approved package operation. |
| `ORA-20022` | `INVALID_ACCOUNT_INPUT` | Normalized email or password hash is absent. |

Constraint errors remain distinct integrity errors: `ORA-02291`/`ORA-02292` map to reference/dependency failures, `ORA-00001` to unique conflicts not pretranslated by the package, and `ORA-02290` to invalid row values. The Java API must not expose raw SQL text to clients.

## Transaction and lock contract

See [ADR-001](adr-001-transaction-locking-and-history-context.md). Lock category, user, then ticket rows; lock multiple IDs ascending; wait at most five seconds; re-read protected predicates after locking. Oracle packages do not begin or commit a transaction.

## Validation

Run `src/main/resources/db/manual/validate_issue3_packages.sql` as `SMARTDESK_OWNER` after Flyway V3. Run `validate_app_privileges.sql` as `SMARTDESK_APP` to verify package access and history denial. The two-session scenario in `src/main/resources/db/manual/README.md` is required for concurrency. Record the exact Oracle version and output; migration syntax or Maven tests alone do not establish Oracle compatibility.

