# Persistent Gemini analysis worker

## Runtime configuration

The API continues to create each ticket and its `PENDING` analysis atomically. AI processing is disabled by default so a missing Gemini credential never prevents the REST API from starting or handling tickets.

Configure these environment variables to enable processing:

| Variable | Default | Purpose |
|---|---:|---|
| `SMARTDESK_AI_ENABLED` | `false` | Enables the scheduled analysis worker. |
| `SMARTDESK_GEMINI_API_KEY` | empty | Gemini Developer API key. Keep it outside source control. |
| `SMARTDESK_GEMINI_MODEL` | `gemini-2.5-flash` | Gemini model identifier. |
| `SMARTDESK_AI_REQUEST_TIMEOUT_MS` | `60000` | Provider request timeout. |
| `SMARTDESK_AI_PROCESSING_LEASE_SECONDS` | `90` | Claim expiry; must exceed the request timeout. |
| `SMARTDESK_AI_POLL_DELAY_MS` | `5000` | Queue poll and expired-claim recovery interval. |

For a local PowerShell session, set the key and enable flag before starting the application:

```powershell
$env:SMARTDESK_GEMINI_API_KEY = "<key>"
$env:SMARTDESK_AI_ENABLED = "true"
```

The worker sends only ticket title and description plus currently active category codes. It does not send employee identity or credentials. Model output is validated and persisted only in `AI_ANALYSES.RECOMMENDATIONS_JSON`; it never updates official ticket category, priority, assignment, or status.

## Processing and recovery

The worker atomically claims one oldest pending analysis, increments its persisted attempt count, writes a UUID token and a 90-second lease, commits, and only then calls Gemini. Success, retry release, and terminal failure updates all match the analysis ID, attempt count, and UUID token, so a stale process cannot overwrite a recovered attempt. Transient provider failures return to `PENDING` until the three-attempt limit. Invalid structured output and non-transient provider errors become `FAILED`. Expired claims are returned to `PENDING`, or marked `FAILED` once all three attempts have been claimed.

## Validation

- Run `./mvnw clean verify` (Windows: `.\mvnw.cmd clean verify`). All CI provider calls are mocked.
- For the manual smoke test, start Oracle and the backend with the environment variables above, create one ticket through the authenticated ticket API, and confirm its analysis reaches `COMPLETED` with JSON recommendations. Confirm the ticket's official category and priority remain unchanged. Then remove the key and verify ordinary ticket creation and management continue to work.
