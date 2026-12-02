# Quality and Manual Validation Plan

## Automated validation

Run on Windows with `.\mvnw.cmd clean verify` or on Linux/macOS with `./mvnw clean verify`. Tests mock the Gemini adapter and do not require Oracle or external provider calls. `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` selects Mockito's subclass mock maker so the JDK 25 test process does not need runtime self-attachment.

## Manual validation matrix

| Area | Procedure | Expected result | Environment |
|---|---|---|---|
| Health and database readiness | Start Oracle and the API with `docker compose up --build`; request `GET /actuator/health/readiness`. | `200` and overall `UP` only when the application and database are healthy; component details remain hidden. | Oracle + Docker |
| Metrics authorization | Request `GET /actuator/metrics` without a session, then as an employee, then as an administrator. | Unauthenticated `401`; employee `403`; administrator receives the metric index. | Running API + authenticated sessions |
| JVM and HTTP metrics | As administrator, request `GET /actuator/metrics/jvm.memory.used` and `GET /actuator/metrics/http.server.requests`. | `200`; values include JVM memory and HTTP request measurements. | Running API |
| AI metrics | Enable the worker with `SMARTDESK_AI_ENABLED=true` and a local `SMARTDESK_GEMINI_API_KEY`; create a ticket and inspect `smartdesk.ai.analysis.attempts`, `smartdesk.ai.analysis.duration`, and `smartdesk.ai.analysis.errors`. | Attempt and duration increase for provider calls; errors increase for failed attempts. | Oracle + Gemini key |
| Authentication and CSRF | Obtain `/api/auth/csrf`, log in with a valid account, try a modifying request without and with the CSRF token, then log out. | Login requires CSRF; valid session is established; modifying requests reject missing tokens; logout invalidates the session. | Seeded account + running API |
| Resource authorization | As employee, try to read/update another employee's ticket and notification; repeat with the assigned technician and administrator roles. | Access is limited to the authenticated user's role and ticket participation; no unrelated notification is returned. | Seeded users + running API |
| Ticket lifecycle and notifications | Create, assign, start, comment, resolve, reject, and close a ticket using the documented REST contract. | Oracle rules remain authoritative; notification rows target the specified participants and mark-read is recipient-scoped and idempotent. | Oracle + seeded users |
| Scheduler and persistence | Create a resolved ticket with an eligible resolution timestamp, run the Oracle scheduler procedure/job in the isolated development database, and inspect status, history and notifications. | Eligible tickets close once; history is recorded; the closure notification is created by Oracle only. | Oracle development database |
| Gemini output and retry handling | Use a development key with one valid response and, where provider controls permit, an invalid response or transient failure. | Valid recommendations persist as suggestions only; invalid/permanent responses fail safely; transient failures retry up to the persisted attempt limit. | Oracle + Gemini key |

## Log-sanitization review

Application logs may include generated record identifiers, stable error labels, attempt counts, exception class names and elapsed durations. They must not include passwords, API keys, cookies, full prompts, ticket descriptions, provider exception messages or Gemini response bodies. The analysis facade logs fixed messages and non-sensitive IDs; the worker logs only an exception class name for unexpected failures. Review representative local logs during the manual checks above before deployment.

## Limitations

Oracle transactions, scheduler execution, authenticated REST flows and a real Gemini request are environment-dependent and are not run by `clean verify`. CI must keep provider interactions mocked and must not require Oracle credentials or a Gemini key.

