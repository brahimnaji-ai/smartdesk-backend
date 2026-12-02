# Ticket management API

All endpoints require an authenticated server-side session and a CSRF token for `POST` and `PUT` requests. Ticket ownership and current technician assignment are checked by the service for every read. The database package revalidates protected changes under lock.

## Endpoints

| Method | Path | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/tickets` | Employee | Create an OPEN ticket and its PENDING AI analysis atomically |
| `GET` | `/api/tickets` | All roles | Search/filter visible tickets; employees see owned tickets, technicians see assigned tickets, admins see all |
| `GET` | `/api/tickets/{id}` | All roles | Read a visible ticket |
| `GET` | `/api/tickets/{id}/history` | All roles | Read immutable Oracle audit history for a visible ticket |
| `GET` | `/api/tickets/{id}/comments` | All roles | Read comments for a visible ticket |
| `POST` | `/api/tickets/{id}/comments` | All roles | Add a comment as an authorized participant; closed tickets reject comments |
| `PUT` | `/api/tickets/{id}/classification` | Admin | Set category and priority while OPEN |
| `POST` | `/api/tickets/{id}/assign` | Admin | Assign an eligible technician, category and priority |
| `POST` | `/api/tickets/{id}/reassign` | Admin | Reassign to a different eligible technician with a reason |
| `POST` | `/api/tickets/{id}/start` | Assigned technician | Start work |
| `POST` | `/api/tickets/{id}/resolve` | Assigned technician | Resolve with a written solution |
| `POST` | `/api/tickets/{id}/resolution/accept` | Owner employee | Accept the resolution and close the ticket |
| `POST` | `/api/tickets/{id}/resolution/reject` | Owner employee | Reject with a reason and return the ticket to IN_PROGRESS |

`GET /api/tickets` accepts `status`, `priority`, `categoryId`, `createdAfter`, `createdBefore`, `title`, `page`, and `size`. Search matches ticket titles. Page size is limited to 100. `createdAfter` is inclusive and `createdBefore` is exclusive.

Classification is restricted to OPEN tickets. Assignment accepts category and priority as required inputs and Oracle validates category activity, technician specialization, status, and actor. Java State Pattern checks provide early feedback; Oracle remains authoritative.

Comment creation calls `PKG_TICKET_COMMENT_MANAGEMENT.ADD_COMMENT`, which locks and rereads the participant and ticket before insertion. APP cannot insert comments directly. Ticket creation writes the ticket and PENDING analysis in the same Spring transaction. Database-generated IDs and timestamps are refreshed before the creation response is returned.

Errors use the standard `{ "code", "message", "timestamp" }` response. Invalid input returns 400; unauthorized access returns 403 (invisible ticket resources return 404); invalid lifecycle transitions return 409.

## Manual REST validation

Use the login and CSRF endpoints documented in the authentication checklist. Verify employee ownership filtering, technician assignment filtering, admin visibility, create atomicity, assignment eligibility, all lifecycle transitions, comment authorization, closed-ticket comment rejection, and validation errors. No Gemini request is made by these endpoints.
