# Issue #2 - SmartDesk database design proposal

**Status:** Corrected proposal approved for issue #2 implementation.
**Authority:** Frozen Cahier des charges v2.0, especially ��02-06 and ��08-13; `AGENTS.md`; current `docs/database/schema.md`; UML2 v2 class model.
**Decision rule:** **Validated** marks requirements from the frozen specification. **Approved design** marks physical choices approved for issue #2; those choices are not claims that the specification dictated their exact implementation.

## 1. Scope and design principles

This proposal defines the conceptual, logical, and Oracle physical models for the seven approved tables only: `USERS`, `CATEGORIES`, `TICKETS`, `TICKET_HISTORY`, `COMMENTS`, `AI_ANALYSES`, and `NOTIFICATIONS`.

- **Validated:** target a normalized relational model (3NF); use Oracle AI Database 26ai, PDB `FREEPDB1`, tablespace `SMARTDESK_DATA`, JPA for ordinary persistence, JDBC for protected PL/SQL operations, and Flyway for immutable versioned schema migrations.
- **Validated:** Oracle constraints enforce row-level integrity. Oracle packages remain authoritative for protected state transitions, assignment, deactivation and specialization changes, and other cross-row rules.
- **Validated:** `SMARTDESK_OWNER` owns schema objects and runs migrations. `SMARTDESK_APP` is the restricted runtime account; it must have no DDL privileges and must not directly update protected attributes.
- **Approved design:** use unquoted uppercase Oracle identifiers, `NUMBER(19)` identity primary keys, explicit named constraints, no `ON DELETE CASCADE`, and `TIMESTAMP(6) WITH TIME ZONE` for event times.

## 2. Validated requirements from the frozen specification

| Area | Validated requirement | Source |
|---|---|---|
| Tables | Exactly the seven tables listed above; target 3NF. | �08, D-027 |
| Users | Unique email; one role from `EMPLOYEE`, `TECHNICIAN`, `ADMIN`; no physical account deletion. Technicians have exactly one specialization; other roles have none. | ��02-05, RF-AUTH-04, RG-ADM-01-04 |
| Categories | Unique code, name, active status; no physical deletion; initial codes are `NETWORK`, `SOFTWARE`, `HARDWARE`, `DATABASE`, `ACCESS`, `OTHER`. | ��05, RG-ADM-05-06 |
| Tickets | Exactly one employee owner; at most one current technician; category and priority may be null while `OPEN`, but are required before assignment; status begins `OPEN`. | �04, RG-TKT-01-03 |
| Lifecycle | States are `OPEN`, `ASSIGNED`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`; priorities are `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`; only specified transitions are allowed; resolution requires a solution; rejection requires a reason and retains the technician; `CLOSED` is terminal. | �04, RG-TKT-05-07 |
| History | State transitions and assignment changes retain date, actor or system origin, and reason when required; history is protected against unauthorized modification. | ��04-05, RG-TKT-08, RG-COM-05 |
| Comments | Plain text, persistent, immutable, authored and dated; one ticket and one author per comment; no comments on closed tickets. | �05, RG-COM-01-04 |
| AI | Ticket and initial `PENDING` analysis are created atomically; one current analysis per ticket; states are `PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`; at most three attempts; interrupted work is recoverable; recommendations remain separate from official classification. | ��06, RG-AI-01-06 |
| Notifications | Persistent, linked to a ticket and recipient; state is `READ` or `UNREAD`; accessible only to the recipient; Oracle creates automatic-closure notifications. | �06 |
| Text and dates | Use `CLOB` for long text, explicit temporal attributes, and justified indexes. | �08 |
| Privileges | DBA administers tablespace, accounts, roles and privileges; OWNER owns and migrates objects; APP has only required `SELECT`, `INSERT`, `UPDATE`, and package `EXECUTE`; no APP DDL or direct update of protected fields. | �09, D-024-D-025, CA-09 |
| Responsibility boundary | Java orchestrates transactions; Oracle validates protected operations and makes atomic updates. Packages do not commit application transactions early. Use definer rights where required. | ��09-10, D-020 |

## 3. Conceptual Data Model (MCD)

### 3.1 Entities and validated business attributes

The entity names and responsibilities below are validated. Where �12 left exact attributes, lengths, or inverse multiplicities open, this proposal records the approved design choice separately from the source requirement.

| Entity | Validated information |
|---|---|
| `USERS` | Identity, unique email, password hash, role, activation, optional category specialization. |
| `CATEGORIES` | Unique code, name, active status. |
| `TICKETS` | Employee owner, optional technician, optional category, priority, status, description, solution, dates. |
| `TICKET_HISTORY` | Ticket, event type, user or system origin, previous/new states and technicians, reason, date. |
| `COMMENTS` | Ticket, author, content, date. |
| `AI_ANALYSES` | Unique ticket reference, state, attempts, dates, recommendations, optional error. |
| `NOTIFICATIONS` | Recipient, ticket, event, message, read status, date. |

### 3.2 Relationships and cardinalities

| Relationship | Validated requirement | Cardinality treatment / model note |
|---|---|---|
| Employee owns ticket | **Validated:** each ticket has exactly one employee owner. | **Proposed inverse count:** an employee may own zero or many tickets. Owner role must be `EMPLOYEE`; validate at the authorized creation boundary. |
| Technician currently assigned to ticket | **Validated:** each ticket has at most one current technician. | **Proposed inverse count:** a technician may have zero or many assigned tickets. Package validates eligibility and transitions. |
| Category classifies ticket | **Validated:** category is optional while `OPEN`, at most one per ticket, and required before assignment. | **Proposed inverse count:** a category may classify zero or many tickets. Row check requires category and priority outside `OPEN`; package validates active category. |
| Category specializes technician | **Validated:** a `TECHNICIAN` has exactly one specialization; `EMPLOYEE` and `ADMIN` have none. | **Proposed inverse count:** a category may specialize zero or many technicians. Active status is package-validated. |
| Ticket has analysis | **Validated:** ticket and `PENDING` analysis are created atomically; only one current analysis per ticket. | **Proposed enforcement:** unique `AI_ANALYSES.ticket_id`; retries update that row. |
| Ticket has history | **Validated:** each history record concerns a ticket and preserves events. | **Proposed cardinality:** each history row references one ticket; a ticket has zero or many rows. APP cannot write history. |
| User authors history | **Validated:** each event records a user actor or system origin. | **Proposed cardinality:** user-origin rows have one actor; system-origin rows have none, represented by `origin` and a nullable actor FK. |
| Ticket has comments | **Validated:** each comment records a ticket, author, content and date. | **Proposed cardinality:** one comment references one ticket and one author; ticket/user can have zero or many. |
| User receives notifications | **Validated:** notifications identify a recipient and are visible only to that recipient. | **Proposed cardinality:** one notification has one recipient; a user can receive zero or many. |
| Ticket has notifications | **Validated:** notifications are linked to tickets; automatic-closure notices are generated by Oracle. | **Proposed cardinality:** one notification references one ticket; a ticket can have zero or many. |

```mermaid
erDiagram
    USERS ||--o{ TICKETS : owns
    USERS o|--o{ TICKETS : assigned_to
    CATEGORIES o|--o{ TICKETS : classifies
    CATEGORIES o|--o{ USERS : specializes_technicians
    TICKETS ||--|| AI_ANALYSES : current_analysis
    TICKETS ||--o{ TICKET_HISTORY : history
    USERS o|--o{ TICKET_HISTORY : actor
    TICKETS ||--o{ COMMENTS : comments
    USERS ||--o{ COMMENTS : authors
    TICKETS ||--o{ NOTIFICATIONS : notifications
    USERS ||--o{ NOTIFICATIONS : receives
```

**MCD caveat:** The diagram renders the proposed inverse counts for review. Conditional rules (technician role, active category, permitted ticket state, author-or-system) are documented separately because ordinary ER cardinalities cannot express them fully.

## 4. Logical Data Model (MLD)

Approved relational notation; `{}` marks a unique key and `[]` a nullable column.

```text
USERS(
  user_id PK,
  email UQ,
  password_hash,
  role,
  is_active,
  must_change_password,
  [specialization_category_id] FK -> CATEGORIES.category_id
)

CATEGORIES(
  category_id PK,
  code UQ,
  name,
  is_active
)

TICKETS(
  ticket_id PK,
  owner_user_id FK -> USERS.user_id,
  [assigned_technician_user_id] FK -> USERS.user_id,
  [category_id] FK -> CATEGORIES.category_id,
  title,
  description,
  [priority],
  status,
  [solution],
  created_at,
  [resolved_at],
  [closed_at]
)

TICKET_HISTORY(
  history_id PK,
  ticket_id FK -> TICKETS.ticket_id,
  event_type,
  origin,
  [actor_user_id] FK -> USERS.user_id,
  [previous_status], [new_status],
  [previous_technician_user_id] FK -> USERS.user_id,
  [new_technician_user_id] FK -> USERS.user_id,
  [reason],
  occurred_at,
  [audit_context_id]
)

COMMENTS(
  comment_id PK,
  ticket_id FK -> TICKETS.ticket_id,
  author_user_id FK -> USERS.user_id,
  content,
  created_at
)

AI_ANALYSES(
  analysis_id PK,
  ticket_id UQ, FK -> TICKETS.ticket_id,
  status,
  attempt_count,
  created_at,
  [processing_started_at], [lease_expires_at], [completed_at],
  [processing_token], [recommendations_json], [error_detail]
)

NOTIFICATIONS(
  notification_id PK,
  ticket_id FK -> TICKETS.ticket_id,
  recipient_user_id FK -> USERS.user_id,
  event_id,
  event_type,
  message,
  read_status,
  created_at,
  [read_at]
)
```

All FK delete actions are proposed as the Oracle default (`NO ACTION`/restrict behavior); no cascade is proposed. The specification prohibits physical deletion of users/categories and requires retention of comments/history. Runtime APP receives no `DELETE` grant.

## 5. Physical Data Model (MPD Oracle)

### 5.1 Conventions

- **Approved ID strategy:** `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY PRIMARY KEY` for each table. `AI_ANALYSES` also has `UNIQUE(ticket_id)` to enforce one current row per ticket.
- `VARCHAR2(n CHAR)` uses character rather than byte length semantics. Exact lengths below are approved.
- **Approved time representation:** `TIMESTAMP(6) WITH TIME ZONE`, default `SYSTIMESTAMP` for event creation times; application binds UTC `OffsetDateTime`. Optional lifecycle times have no default.
- `CLOB` is used for unbounded/long prose or structured AI output. No CLOB is used in an index.
- Use `CHAR(1)` `Y`/`N` flags by project choice. Oracle AI Database 26ai supports SQL `BOOLEAN`; this schema retains character flags for consistency and straightforward Java/JPA mapping.
- Constraint names use `PK_`, `FK_`, `UQ_`, `CK_`; index names use `IX_`.

### 5.2 Table `USERS`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `user_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_USERS`; surrogate key. |
| `email` | `VARCHAR2(254 CHAR)` | No | - | `UQ_USERS_EMAIL`; normalize to lowercase before insert/update (proposal). |
| `password_hash` | `VARCHAR2(60 CHAR)` | No | - | Stores BCrypt hash; never plaintext. |
| `role` | `VARCHAR2(16 CHAR)` | No | - | `CK_USERS_ROLE`: `EMPLOYEE`, `TECHNICIAN`, `ADMIN`. |
| `is_active` | `CHAR(1 CHAR)` | No | `'Y'` | `CK_USERS_ACTIVE`: `Y` or `N`. |
| `must_change_password` | `CHAR(1 CHAR)` | No | `'Y'` | `CK_USERS_MUST_CHANGE`: `Y` or `N`; supports RF-AUTH-02 temporary-password first-login requirement. |
| `specialization_category_id` | `NUMBER(19)` | Yes | `NULL` | `FK_USERS_CATEGORY`; `CK_USERS_SPECIALIZATION`: required iff role is `TECHNICIAN`; forbidden for other roles. |

**Implemented row checks:**

- `CK_USERS_ROLE`: role is one of the three validated role values.
- `CK_USERS_EMAIL_LOWER`: `email = LOWER(email)` for the proposed canonical lowercase storage rule.
- `CK_USERS_ACTIVE` and `CK_USERS_MUST_CHANGE`: values are `Y` or `N`.
- `CK_USERS_SPECIALIZATION`: `(role = 'TECHNICIAN' AND specialization_category_id IS NOT NULL) OR (role IN ('EMPLOYEE','ADMIN') AND specialization_category_id IS NULL)`.
- `FK_USERS_CATEGORY` ensures the specialization category exists. Its active status must be validated by `PKG_USER_MANAGEMENT`; a normal FK cannot enforce active-category membership.

### 5.3 Table `CATEGORIES`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `category_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_CATEGORIES`. |
| `code` | `VARCHAR2(30 CHAR)` | No | - | `UQ_CATEGORIES_CODE`; unique stable code. |
| `name` | `VARCHAR2(100 CHAR)` | No | - | Human-readable category name. |
| `is_active` | `CHAR(1 CHAR)` | No | `'Y'` | `CK_CATEGORIES_ACTIVE`: `Y` or `N`; deactivation through category procedure. |

The six initial category codes are validated. Their display names were not specified; the approved seed uses the same uppercase values as initial display names.

### 5.4 Table `TICKETS`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `ticket_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_TICKETS`. |
| `owner_user_id` | `NUMBER(19)` | No | - | `FK_TICKETS_OWNER`; one employee owner. |
| `assigned_technician_user_id` | `NUMBER(19)` | Yes | `NULL` | `FK_TICKETS_TECHNICIAN`; current technician, at most one. |
| `category_id` | `NUMBER(19)` | Yes | `NULL` | `FK_TICKETS_CATEGORY`; null allowed while `OPEN`; package validates active/compatible category. |
| `title` | `VARCHAR2(200 CHAR)` | No | - | Required by RF-TKT-01. |
| `description` | `CLOB` | No | - | Long ticket description. |
| `priority` | `VARCHAR2(10 CHAR)` | Yes | `NULL` | `CK_TICKETS_PRIORITY`; null allowed while `OPEN`. |
| `status` | `VARCHAR2(20 CHAR)` | No | `'OPEN'` | `CK_TICKETS_STATUS`; database initial state. |
| `solution` | `CLOB` | Yes | `NULL` | Required before resolution; written via protected package. |
| `created_at` | `TIMESTAMP(6) WITH TIME ZONE` | No | `SYSTIMESTAMP` | Explicit creation time. |
| `resolved_at` | `TIMESTAMP(6) WITH TIME ZONE` | Yes | `NULL` | Latest resolution time; reset/updated by lifecycle package; drives the seven-day deadline. |
| `closed_at` | `TIMESTAMP(6) WITH TIME ZONE` | Yes | `NULL` | Set only on accepted or automatic closure. |

**Implemented row checks:**

- `CK_TICKETS_STATUS`: `OPEN`, `ASSIGNED`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`.
- `CK_TICKETS_PRIORITY`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` when non-null.
- `CK_TICKETS_CLASSIFIED`: every non-`OPEN` ticket has both `category_id` and `priority`.
- `CK_TICKETS_TECHNICIAN_STATE`: `OPEN` rows have no assigned technician; every subsequent state has one.
- `CK_TICKETS_RESOLUTION`: `RESOLVED`/`CLOSED` rows have `resolved_at`; `OPEN`, `ASSIGNED`, and `IN_PROGRESS` rows have no `resolved_at`. Rejection clears `resolved_at`; a later resolution writes a new timestamp. The package also requires a solution because Oracle CHECK constraints cannot reference a CLOB for this test.
- `CK_TICKETS_CLOSURE`: `CLOSED` rows have `closed_at`; all other states have `closed_at IS NULL`.

These checks enforce valid row shapes, not legal transitions or role/eligibility rules. Transition and eligibility validation belongs in `PKG_TICKET_MANAGEMENT`.

### 5.5 Table `TICKET_HISTORY`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `history_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_TICKET_HISTORY`; append row identifier. |
| `ticket_id` | `NUMBER(19)` | No | - | `FK_HISTORY_TICKET`. |
| `event_type` | `VARCHAR2(32 CHAR)` | No | - | `CK_HISTORY_EVENT`; proposed event vocabulary below. |
| `origin` | `VARCHAR2(8 CHAR)` | No | `'USER'` | `CK_HISTORY_ORIGIN`: `USER` or `SYSTEM`. |
| `actor_user_id` | `NUMBER(19)` | Yes | `NULL` | `FK_HISTORY_ACTOR`; required for `USER`, null for `SYSTEM`. |
| `previous_status` | `VARCHAR2(20 CHAR)` | Yes | `NULL` | `CK_HISTORY_PREVIOUS_STATUS`; null when event has no prior state. |
| `new_status` | `VARCHAR2(20 CHAR)` | Yes | `NULL` | `CK_HISTORY_NEW_STATUS`; null for assignment/classification-only events. |
| `previous_technician_user_id` | `NUMBER(19)` | Yes | `NULL` | `FK_HISTORY_OLD_TECHNICIAN`. |
| `new_technician_user_id` | `NUMBER(19)` | Yes | `NULL` | `FK_HISTORY_NEW_TECHNICIAN`. |
| `reason` | `VARCHAR2(1000 CHAR)` | Yes | `NULL` | Required for proposed `REASSIGNED` and `REJECTED` events. |
| `occurred_at` | `TIMESTAMP(6) WITH TIME ZONE` | No | `SYSTIMESTAMP` | Event time. |
| `audit_context_id` | `VARCHAR2(36 CHAR)` | Yes | `NULL` | Correlates the history row to the transaction/request context set by the later auditing implementation. |

**Approved `event_type` values:** `CREATED`, `CLASSIFIED`, `ASSIGNED`, `REASSIGNED`, `STARTED`, `RESOLVED`, `REJECTED`, `RESOLUTION_ACCEPTED`, `MANUALLY_CLOSED`, `AUTO_CLOSED`. The specification validates the underlying events but does not prescribe stored event codes. `CK_HISTORY_ACTOR_ORIGIN` enforces the user/system actor rule; status checks use the validated ticket state set. The owner-owned history trigger/package writes rows; APP has no direct `INSERT`, `UPDATE`, or `DELETE` privilege.

### 5.6 Table `COMMENTS`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `comment_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_COMMENTS`. |
| `ticket_id` | `NUMBER(19)` | No | - | `FK_COMMENTS_TICKET`. |
| `author_user_id` | `NUMBER(19)` | No | - | `FK_COMMENTS_AUTHOR`. |
| `content` | `CLOB` | No | - | Plain-text comment; no HTML interpretation. |
| `created_at` | `TIMESTAMP(6) WITH TIME ZONE` | No | `SYSTIMESTAMP` | Chronological display. |

No update/delete API privilege is granted. Before insertion, the corresponding comment operation will lock the ticket row and revalidate that it is not closed; this serializes comment creation against concurrent closure. The service/package implementation is assigned to a later issue.

### 5.7 Table `AI_ANALYSES`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `analysis_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_AI_ANALYSES`. |
| `ticket_id` | `NUMBER(19)` | No | - | `FK_ANALYSES_TICKET` and `UQ_ANALYSES_TICKET`; one current analysis per ticket. |
| `status` | `VARCHAR2(12 CHAR)` | No | `'PENDING'` | `CK_ANALYSES_STATUS`: `PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`. |
| `attempt_count` | `NUMBER(1)` | No | `0` | `CK_ANALYSES_ATTEMPTS`: between 0 and 3. |
| `created_at` | `TIMESTAMP(6) WITH TIME ZONE` | No | `SYSTIMESTAMP` | Initial analysis creation. |
| `processing_started_at` | `TIMESTAMP(6) WITH TIME ZONE` | Yes | `NULL` | Most recent processing claim. |
| `lease_expires_at` | `TIMESTAMP(6) WITH TIME ZONE` | Yes | `NULL` | Proposed recovery lease for interrupted processing. |
| `completed_at` | `TIMESTAMP(6) WITH TIME ZONE` | Yes | `NULL` | Completion time. |
| `processing_token` | `VARCHAR2(36 CHAR)` | Yes | `NULL` | UUID claim token; conditional worker updates also match the current attempt number. |
| `recommendations_json` | `CLOB` | Yes | `NULL` | Structured validated recommendation; `CK_ANALYSES_JSON` requires valid JSON when present. |
| `error_detail` | `CLOB` | Yes | `NULL` | Optional failure detail; sensitive data must not be logged or exposed. |

`CK_ANALYSES_CLAIM` requires a processing token, start time, and lease while `PROCESSING`, and clears token/lease in other states. Each claim uses a fresh UUID token. Worker completion/failure must be an atomic conditional update that matches the current `attempt_count` and `processing_token`; a stale worker then updates zero rows. Java worker state updates remain separate from official ticket category/priority updates. No AI history table is proposed: the approved model allows only seven tables and specifies one current analysis; attempts and latest processing metadata stay on that row.

### 5.8 Table `NOTIFICATIONS`

| Column | Approved Oracle type | Null? | Default | Constraint / purpose |
|---|---|---:|---|---|
| `notification_id` | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` | No | Identity | `PK_NOTIFICATIONS`. |
| `ticket_id` | `NUMBER(19)` | No | - | `FK_NOTIFICATIONS_TICKET`. |
| `recipient_user_id` | `NUMBER(19)` | No | - | `FK_NOTIFICATIONS_RECIPIENT`. |
| `event_id` | `VARCHAR2(36 CHAR)` | No | - | Stable UUID for one notification-producing event occurrence; unique with recipient. |
| `event_type` | `VARCHAR2(32 CHAR)` | No | - | `CK_NOTIFICATIONS_EVENT`; proposed codes below. |
| `message` | `VARCHAR2(1000 CHAR)` | No | - | Bounded short notification text; change to CLOB only if approved maximum is larger. |
| `read_status` | `VARCHAR2(8 CHAR)` | No | `'UNREAD'` | `CK_NOTIFICATIONS_READ_STATUS`: `READ` or `UNREAD`. |
| `created_at` | `TIMESTAMP(6) WITH TIME ZONE` | No | `SYSTIMESTAMP` | Creation time. |
| `read_at` | `TIMESTAMP(6) WITH TIME ZONE` | Yes | `NULL` | Proposed read time; consistent with `read_status`. |

**Approved notification event identifiers:** `TICKET_CREATED`, `TICKET_ASSIGNED`, `TICKET_REASSIGNED`, `TICKET_STARTED`, `TICKET_RESOLVED`, `TICKET_REJECTED`, `TICKET_MANUALLY_CLOSED`, `TICKET_AUTO_CLOSED`, `COMMENT_ADDED`. The event producer assigns one stable UUID to each event occurrence and reuses it on retries. `UQ_NOTIF_EVENT_RECIPIENT(event_id, recipient_user_id)` prevents duplicate delivery rows for that recipient while distinct repeated events of the same type receive new UUIDs. `CK_NOTIFICATIONS_READ_AT` enforces `READ` iff `read_at IS NOT NULL`; only `read_status` and `read_at` are directly updatable by APP. Recipient filtering remains enforced on every REST read.

## 6. Constraint catalogue

| Table | Primary / unique constraints | Foreign keys | Proposed checks |
|---|---|---|---|
| `USERS` | `PK_USERS(user_id)`, `UQ_USERS_EMAIL(email)` | `FK_USERS_CATEGORY(specialization_category_id)` | `CK_USERS_ROLE`, `CK_USERS_ACTIVE`, `CK_USERS_MUST_CHANGE`, `CK_USERS_EMAIL_LOWER`, `CK_USERS_SPECIALIZATION`. |
| `CATEGORIES` | `PK_CATEGORIES(category_id)`, `UQ_CATEGORIES_CODE(code)` | - | `CK_CATEGORIES_ACTIVE`. |
| `TICKETS` | `PK_TICKETS(ticket_id)` | `FK_TICKETS_OWNER(owner_user_id)`, `FK_TICKETS_TECHNICIAN(assigned_technician_user_id)`, `FK_TICKETS_CATEGORY(category_id)` | `CK_TICKETS_STATUS`, `CK_TICKETS_PRIORITY`, `CK_TICKETS_CLASSIFIED`, `CK_TICKETS_TECHNICIAN_STATE`, `CK_TICKETS_RESOLUTION`, `CK_TICKETS_CLOSURE`. |
| `TICKET_HISTORY` | `PK_TICKET_HISTORY(history_id)` | `FK_HISTORY_TICKET(ticket_id)`, `FK_HISTORY_ACTOR(actor_user_id)`, `FK_HISTORY_OLD_TECHNICIAN(previous_technician_user_id)`, `FK_HISTORY_NEW_TECHNICIAN(new_technician_user_id)` | `CK_HISTORY_EVENT`, `CK_HISTORY_ORIGIN`, `CK_HISTORY_ACTOR_ORIGIN`, `CK_HISTORY_PREVIOUS_STATUS`, `CK_HISTORY_NEW_STATUS`, `CK_HISTORY_REASON_REQUIRED`. |
| `COMMENTS` | `PK_COMMENTS(comment_id)` | `FK_COMMENTS_TICKET(ticket_id)`, `FK_COMMENTS_AUTHOR(author_user_id)` | No cross-row check can enforce "not closed"; service/package boundary does so. |
| `AI_ANALYSES` | `PK_AI_ANALYSES(analysis_id)`, `UQ_ANALYSES_TICKET(ticket_id)` | `FK_ANALYSES_TICKET(ticket_id)` | `CK_ANALYSES_STATUS`, `CK_ANALYSES_ATTEMPTS`, `CK_ANALYSES_CLAIM`, `CK_ANALYSES_JSON`. |
| `NOTIFICATIONS` | `PK_NOTIFICATIONS(notification_id)`, `UQ_NOTIF_EVENT_RECIPIENT(event_id, recipient_user_id)` | `FK_NOTIFICATIONS_TICKET(ticket_id)`, `FK_NOTIFICATIONS_RECIPIENT(recipient_user_id)` | `CK_NOTIFICATIONS_EVENT`, `CK_NOTIFICATIONS_READ_STATUS`, `CK_NOTIFICATIONS_READ_AT`. |

All FK constraints should be `ENABLE VALIDATE`, named, and have no delete cascade. Unique key constraints create their own supporting indexes; no duplicate indexes should be added for those keys.

## 7. Index proposal and rationale

Oracle creates indexes for primary and unique constraints. The following non-unique indexes are proposed only for documented lookup, authorization, workload, history, and worker paths:

| Index | Columns | Rationale |
|---|---|---|
| `IX_USERS_SPECIALIZATION` | `(specialization_category_id, is_active, role)` | Check active technicians/specialization dependencies before category deactivation or specialization changes. |
| `IX_TICKETS_OWNER_STATE` | `(owner_user_id, status, created_at)` | Owner-scoped lists, state filters and chronological ticket views. |
| `IX_TICKETS_TECH_STATE` | `(assigned_technician_user_id, status)` | Technician assignment views and dynamic active-workload count for `ASSIGNED` / `IN_PROGRESS`. |
| `IX_TICKETS_CATEGORY_STATE` | `(category_id, status)` | Category reports and category deactivation dependency checks. |
| `IX_TICKETS_STATUS_RESOLVED` | `(status, resolved_at)` | Scheduler query for resolved tickets whose seven-day deadline has elapsed. |
| `IX_HISTORY_TICKET_TIME` | `(ticket_id, occurred_at)` | Append history retrieval in ticket chronology. |
| `IX_COMMENTS_TICKET_TIME` | `(ticket_id, created_at)` | Chronological ticket comments. |
| `IX_NOTIF_RECIPIENT_READ_TIME` | `(recipient_user_id, read_status, created_at)` | Recipient-only unread/read notification lists. |
| `IX_ANALYSES_QUEUE` | `(status, lease_expires_at)` | Worker polling and expired-lease recovery. |

**Index decisions to verify after representative SQL exists:** table volume is not specified, so the proposal avoids low-selectivity standalone indexes on flags and status fields. Confirm actual plans with Oracle `EXPLAIN PLAN`/`DBMS_XPLAN` after queries are implemented; remove any index not used by approved query patterns.

## 8. Oracle accounts, roles, and privilege proposal

### 8.1 Principals

| Principal | Proposed responsibilities / privileges |
|---|---|
| DBA administrator | Runs separate administrative scripts to provision `SMARTDESK_DATA`, users and roles, grants and backups. It is an operator principal, not an application credential. Keep its name/secret environment-managed; use SYSDBA only for bootstrap if no dedicated operator account exists. |
| `SMARTDESK_OWNER` | Owns the seven tables and schema objects; Flyway connects as this account. Proposed current-phase system grants: `CREATE SESSION`, `CREATE TABLE`, `CREATE VIEW`, `CREATE PROCEDURE`, `CREATE TRIGGER`; add `CREATE TYPE` only if approved objects need user-defined types. Identity columns do not require application-created sequences; omit `CREATE SEQUENCE` unless a later approved migration uses them. No `ANY` privileges or DBA role. Defer `CREATE JOB` until the Scheduler issue requires it. |
| `SMARTDESK_APP` | Runtime login only; receives `CREATE SESSION` and membership in proposed `SMARTDESK_RUNTIME_ROLE`. No DDL, no ownership, no direct access as SYS/SYSTEM. |
| `SMARTDESK_RUNTIME_ROLE` | Proposed least-privilege object grants, managed by DBA scripts and granted to `SMARTDESK_APP`. |

OWNER receives a proposed bounded quota of `2G ON SMARTDESK_DATA`, aligned with the current local tablespace file cap; DBA approves a lower quota if the deployment capacity is smaller. Do not grant `UNLIMITED TABLESPACE`.

### 8.2 Proposed runtime object grants

| Object | `SELECT` | `INSERT` | `UPDATE` | `DELETE` | Protected path |
|---|---|---|---|---|---|
| `USERS` | All columns needed for authentication/authorization | None | `must_change_password` only; credential changes use the approved protected user operation | None | Account creation must use `PKG_USER_MANAGEMENT` to validate role and specialization. This issue creates the schema only; package implementation and its EXECUTE grant are deferred to the package issue. |
| `CATEGORIES` | All | Category creation columns | Name only; no direct `is_active` update | None | Deactivation through category procedure with active-technician/open-ticket checks. |
| `TICKETS` | All authorized reads | `owner_user_id`, `title`, `description` only; DB supplies `OPEN` and creation time | None | None | Ticket creation remains ordinary JPA persistence; application validates that the owner is an employee. Classification, priority, status, technician, solution and lifecycle dates only through `PKG_TICKET_MANAGEMENT`. |
| `TICKET_HISTORY` | All | None | None | None | Owner-owned trigger/package appends immutable rows. |
| `COMMENTS` | All authorized reads | `ticket_id`, `author_user_id`, `content` | None | None | Future comment use case must lock and revalidate ticket status before insert so concurrent closure cannot admit a comment. That business implementation is deferred. |
| `AI_ANALYSES` | All | Ticket/status/created fields for atomic initial row | Analysis state, attempts, lease, recommendation and error fields | None | These are AI processing data, never authoritative ticket values. |
| `NOTIFICATIONS` | All authorized reads | Event notification fields | `read_status`, `read_at` only | None | Scheduler-owned logic creates automatic-closure notifications. |

Column-level grants are used so APP cannot set protected ticket values on initial inserts or update protected columns directly. Schema-qualified JPA mappings target `SMARTDESK_OWNER` while the datasource authenticates as `SMARTDESK_APP`; Hibernate `default_schema` is also set to `SMARTDESK_OWNER`. The mapping omits database-defaulted/protected columns from inserts. Oracle 26ai verification is required for these grants and Hibernate behavior before deployment.

**Package boundary:** `PKG_TICKET_MANAGEMENT` owns assignment, reassignment, start, resolution, rejection, closure, official classification and priority changes. `PKG_USER_MANAGEMENT` validates role and specialization when creating an account and owns account deactivation and specialization changes with dependency checks. A category procedure owns deactivation validation. These names/responsibilities are validated as indicative in �08; exact signatures are later issue scope. Grant `EXECUTE` only after each package exists. Protected packages use `AUTHID DEFINER` when needed, do not commit prematurely, lock and revalidate relevant rows, and map invalid operations to application errors.

**Cross-table enforcement:** A foreign key proves that a referenced user/category exists but cannot prove the user's role or the category's active status. `PKG_USER_MANAGEMENT` validates role and specialization during account creation. Ticket creation remains JPA; the application validates the selected owner has the `EMPLOYEE` role. Classification/assignment and specialization/deactivation packages validate category activity and eligibility. No FK/CHECK is claimed to enforce those cross-table facts.

**Grant sequencing proposal:** DBA scripts create the runtime role/account and grant `CREATE SESSION`; `SMARTDESK_OWNER` grants object privileges on objects it owns (through reviewed versioned migrations or a separately reviewed grant script). Never place passwords in SQL files or migrations. Do not let APP own objects or modify `SMARTDESK_OWNER` objects.

## 9. Java, Oracle, and Flyway responsibility boundaries

| Concern | Java / JPA / JDBC | Oracle / PL/SQL |
|---|---|---|
| Ordinary reads and persistence | JPA for ordinary reads, ticket creation, analysis and notification persistence, coordinated on the same datasource. | Constraints provide durable relational integrity. |
| Protected ticket transitions and assignment | JDBC calls approved package operations; Java opens/orchestrates the transaction. | `PKG_TICKET_MANAGEMENT` validates state/role/specialization under lock and applies atomic changes. |
| User/category dependency changes | JDBC calls protected package/procedure. | Packages/procedure validate dependencies and apply active/specialization changes atomically. |
| History | Read through JPA or JDBC as appropriate. | The later issue #3 trigger writes history in the same transaction as the ticket change (no autonomous transaction). `audit_context_id` provides correlation support; trigger and transaction-scoped audit context are deferred. APP cannot insert/update/delete history. |
| AI | Worker persists current analysis/retry state and validated structured recommendations. | AI recommendation data is not official classification and cannot drive ticket status/assignment. |
| Notifications | JPA persists ordinary notifications; recipient authorization is enforced by REST. | Scheduler-owned closure path creates automatic-closure notifications. |
| Migrations | Flyway runs with `SMARTDESK_OWNER`; Hibernate runs with `ddl-auto: validate`. | OWNER owns DDL; APP has no DDL. Applied migration files are immutable. |

Issue #2 implements schema, grants, migrations, seeds, JPA metadata mappings and manual validation only. PL/SQL business packages, history triggers/audit-context setup, Scheduler jobs and business APIs remain out of scope.

## 10. Migration and seed plan

The approved model is implemented with immutable versioned migrations in this order:

1. `V1__create_smartdesk_schema.sql`: seven tables, keys, checks and indexes.
2. `V2__seed_initial_categories.sql`: insert the six validated initial category codes, using the code as the initial display name.
3. Later issues add PL/SQL packages, triggers and Scheduler objects in new migrations; never edit an applied migration.

Administrative scripts remain separate from Flyway for tablespace/user/role provisioning. Account passwords and DB secrets are supplied at execution time, not embedded in repository files. No demonstration users are proposed until their credentials/ownership are approved; never seed passwords or secrets.

## 11. Approved design choices and remaining verification

The human approval authorizes implementation of the choices in this proposal. Table rows below preserve each choice's rationale; they are not pending approval gates. The remaining Oracle runtime checks are validation work, not design approval items.

| Design choice | Approved choice | Rationale |
|---|---|---|
| Surrogate primary-key strategy | `NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY` for all tables; retain `analysis_id` plus unique `ticket_id`. | Oracle-native, consistent JPA `Long` mapping and preserves simple stable references; unique ticket key enforces one current analysis. Confirm identity columns are acceptable for the academic MPD. |
| Exact lengths | Approve the proposed lengths in �5: email 254, BCrypt hash 60, role 16, category code 30/name 100, ticket title 200, event 32, reason 1000, notification message 1000 characters. | Frozen spec intentionally does not set lengths. These are proposed limits and must be confirmed against professor/course expectations before DDL. |
| User display name | Omit a display-name column unless a source requirement or professor requires one; use email for identity in this schema. | UML lists email/hash/role/active; adding employee-profile attributes would expand scope. |
| Email casing | Store lowercase-normalized email and enforce unique normalized value. | Avoids duplicate logins differing only by case; �05 validates uniqueness but does not specify case semantics. Approve normalization rule. |
| Password first-login flag | Include `must_change_password`, default `Y` for provisioned temporary credentials. | RF-AUTH-02 requires forced change on first access; source UML omits the implementation flag. |
| Timestamp representation | Use `TIMESTAMP(6) WITH TIME ZONE`, default `SYSTIMESTAMP`, bind UTC values from Java. | Explicit time-zone semantics avoid host-local-time ambiguity for seven-day closure and reporting. Confirm if course expects plain `TIMESTAMP`/UTC convention instead. |
| Event code vocabularies | Use the listed ticket states/priorities/AI/read values; approve the proposed history and notification event codes. | The state/status sets are fixed, but persisted event code strings are not. Check constraints make those strings part of the schema contract. |
| Analysis recovery lease | Add nullable `lease_expires_at` and `processing_started_at`; keep retries on the single analysis row. | RG-AI-02 requires recovery of interrupted work after a timeout; no timeout duration is specified, so the duration remains worker configuration, not a column constant. |
| AI recommendation format | Store validated structured output as JSON text in `CLOB` with Oracle `IS JSON` validation. | Preserves the validated structure while avoiding an ORM-specific native JSON mapping. Confirm JSON-in-CLOB is preferred over separate typed columns. |
| Category seeds | Seed the six validated codes; use the code as the initial display name until localized names are provided. | The codes are specified, but display names and localization are not. No demo accounts are seeded. |
| History reason limit and event list | Use `VARCHAR2(1000 CHAR)` for reasons and the �5 event list; require reason for reassignment/rejection. | Source requires reasons but not their length or stored event codes. Review maximum and enum list before constraints become immutable. |
| Read timestamp | Add `read_at`; require it exactly when `read_status='READ'`. | The status is validated; a timestamp is not required explicitly, but makes notification audit and ordering unambiguous. |
| APP role/grant granularity | Use `SMARTDESK_RUNTIME_ROLE`, column-level DML grants, no deletes, and package `EXECUTE` for protected changes. | Implements least privilege and CA-09. Confirm exact direct-write columns and grant sequencing with the selected Hibernate inserts. |
| Account/ticket creation enforcement | Account creation uses `PKG_USER_MANAGEMENT` to validate role and specialization. Ticket creation uses ordinary JPA persistence with application validation that the owner is an employee. | Aligns account-role validation with the protected package boundary while preserving the explicit ordinary ticket-creation path. |
| Account-provisioning DBA principal | Use an externally managed DBA administrator session for separate bootstrap scripts; do not create a reusable high-privilege app-adjacent account. | The DBA responsibility is validated, but a named DBA Oracle account/role is not. Keeps administration distinct from runtime without adding a high-privilege credential. |
| Audit identifiers | Keep lifecycle audit in `TICKET_HISTORY` and include nullable `audit_context_id` for transaction/request correlation. Trigger and transaction-scoped audit context are issue #3. | Provides correlation support without adding tables or implementing audit behavior in issue #2. |
| Category/name mutation policy | Treat `code` as stable after creation; allow name edits; route active/inactive changes through the category procedure. | �05 allows rename and logical activation/deactivation but does not define whether code can change. Stable codes preserve FKs/AI references. |
| Index set | Approve �7 indexes; validate with actual reporting/query plans and remove redundant indexes. | The specification requires justified indexes, but does not prescribe query workload cardinality or table size. |
| Physical deletion policy | Use no cascade; APP has no delete privilege; users/categories never physically deleted. For operational rows, prohibit app deletes and use separately approved DBA retention policy if needed. | Matches account/category non-deletion, comment/history retention and avoids accidental loss through FK cascades. |
| Existing OWNER bootstrap grants | Grant OWNER only `CREATE SESSION`, `CREATE TABLE`, `CREATE VIEW`, `CREATE PROCEDURE`, and `CREATE TRIGGER` for this phase; defer `CREATE JOB`, `CREATE SEQUENCE`, `CREATE TYPE`, and unlimited quota. | Keeps the owner limited to current migration needs; Oracle identity columns do not require granting CREATE SEQUENCE to the application. |
| Technical enforcement of conditional rules | Put cross-row/state rules in definer-rights packages; keep CHECK/FK/UNIQUE constraints for row-local and referential facts. | Oracle CHECK constraints cannot safely implement cross-table role/category/active-ticket rules; �09 makes Oracle packages authoritative. |

## 12. Validation plan and current execution status

Oracle 26ai documentation confirms SQL `BOOLEAN` support and `IS JSON` support for `CLOB` columns in check constraints. Ordinary check constraints cannot inspect the `solution` CLOB, so the non-empty solution rule belongs to `PKG_TICKET_MANAGEMENT`; the schema checks the resolution timestamp only. References: [Oracle 26ai SQL BOOLEAN](https://docs.oracle.com/en/database/oracle/oracle-database/26/nfcoa/all-nfg.html), [Oracle 26ai IS JSON](https://docs.oracle.com/en/database/oracle/oracle-database/26/sqlrf/is-json-condition.html), [Oracle constraints and LOB restrictions](https://docs.oracle.com/en/database/oracle/oracle-database/19/sqlrf/constraint.html).

These documentation checks do not substitute for verification against the actual configured Oracle 26ai instance. The Docker Engine is inaccessible in the current environment, so the Oracle and Hibernate runs below remain outstanding.

- Apply migrations to Oracle 26ai `FREEPDB1` using `SMARTDESK_OWNER`; verify all seven tables, constraints and indexes.
- Re-run Flyway and verify it reports no pending migration and does not alter an applied file.
- Start the application as `SMARTDESK_APP`; confirm Hibernate `ddl-auto: validate` succeeds.
- As APP, verify DDL and direct updates to protected ticket/user/category columns fail; verify only approved direct DML and package `EXECUTE` succeed.
- Use negative SQL cases for duplicate email/category code, invalid role/status/priority/read state, invalid technician-specialization nullability, missing category/priority before assignment, invalid AI attempt count, and malformed JSON.
- Verify package-level scenarios under concurrent updates: assignment eligibility, reassignment reason, resolution solution, rejection reason, terminal closure, specialization/category dependency checks, and notification ownership.
- Run the SQL scripts in `src/main/resources/db/manual/` on the configured Oracle 26ai PDB and record its version and output. A migration script or JDBC test alone is not evidence of instance compatibility.

## 13. Approval status

- [x] Conceptual cardinalities and role-conditional relationships.
- [x] Columns, types, lengths, nullability and defaults.
- [x] PK generation, status/event vocabularies, category seeds and logical deletion.
- [x] Index set and restricted APP privilege matrix.
- [x] Corrections supplied in the implementation approval request.

The proposal was corrected per the approved decisions and is the design baseline for issue #2. Actual-instance Oracle verification remains outstanding until the Oracle container can be started.

