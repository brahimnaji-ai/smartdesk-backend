# ADR-005: Persistent AI analysis worker timing and recovery

- **Status:** Accepted
- **Date:** 2026-12-02
- **Context:** Issue #9 requires a persisted asynchronous Gemini worker and bounded recovery, while the frozen specification leaves the request timeout and stale-work expiry unspecified. The project owner authorized choosing and recording unresolved values in an ADR.

## Decision

1. Set the Gemini request timeout to 60 seconds.
2. Claim each analysis for 90 seconds. The 30-second margin allows the timed-out request to unwind and the result to be persisted before another worker reclaims it.
3. Poll the queue every 5 seconds. A database compare-and-set claim and UUID processing token prevent two application instances from owning the same attempt.
4. Scan expired claims on each poll. Return an expired claim to `PENDING` when fewer than three attempts have been claimed; otherwise move it to `FAILED`. Clear the token and lease in either case.
5. Retry provider failures classified as transient, up to three total persisted attempts. Treat invalid structured output and non-transient provider errors as permanent and mark the analysis `FAILED` immediately.
6. Persist no provider exception text. Store stable, non-sensitive error labels so keys, request content, and provider diagnostics cannot leak through database reads or logs.
7. Keep queue state changes in short database transactions. Perform each Gemini request only after the claim transaction has committed; complete or release it in a new transaction using both attempt count and processing token as compare-and-set predicates.

## Consequences

- The worker resumes queued and expired analyses after application restart without a broker.
- A request may be repeated if the process dies after Gemini responds but before the result commits; the token prevents that stale attempt from overwriting a later claim.
- When `SMARTDESK_AI_ENABLED` is false (the default), ticket creation remains available and analyses remain `PENDING`. Enabling the worker requires `SMARTDESK_AI_ENABLED=true` and `SMARTDESK_GEMINI_API_KEY`.
- Retry backoff is the configured five-second queue poll delay; total persisted attempts remain capped at three.

## Validation

Unit tests cover lease recovery, stale-token compare-and-set behavior, retry limits and permanent failures. The Gemini smoke test is manual and must use a configured secret; CI uses a mocked `TicketAnalyzer` only.
