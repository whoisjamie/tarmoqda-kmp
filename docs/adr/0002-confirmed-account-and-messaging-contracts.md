# ADR 0002: Wire previously-unconfirmed account and messaging contracts

Status: Accepted

## Decision

Enable and wire three capabilities that were previously blocked pending backend confirmation, now that the backend contracts are verified:

- Account deletion (`DELETE /client/me`): a server-side soft-delete that revokes sessions. The Settings screen's delete-account row is enabled, gated behind a destructive confirmation dialog, and a successful deletion tears down the local session identically to logout. This remains an online-only mutation — it is never queued offline, consistent with the existing rule that authentication, OTP and other destructive account actions are never queued (`docs/OFFLINE_AND_SYNC.md`).
- Push-token removal on sign-out (`DELETE /client/me/push`): previously only registration (`PUT`) was wired; the token was never dropped on sign-out, so a signed-out device could keep receiving pushes for an account it no longer represents.
- Conversation thread history (`GET /messaging/{id}/messages?limit&before`): the chat screen previously seeded its message list from only the conversation summary's `lastMessage`. It now loads a real paginated thread and supports loading older pages.

Also corrected two contract mismatches discovered while wiring the above: the duplicate-application signal is HTTP `400` with a message marker, never `409` as previously assumed; and the message timestamp DTO field is `createdAt` on the wire, not `sentAt` (the latter never matched any real key and silently deserialized to null, which is why conversation ordering by last-message time was effectively unordered).

## Rationale

`docs/API_CONTRACTS.md` and `docs/IMPLEMENTATION_STATUS.md` had marked these endpoints conditional pending backend deployment. The backend now implements and documents all of them (see the referenced backend `docs/02-client.md` and `docs/messaging` route comments). Per AGENTS.md rule 3 (production backend contract is the top authority) and rule 14 (API contract changes must not be silent), this ADR records the change explicitly rather than adjusting behavior without a decision trail.

## Consequences

`docs/API_CONTRACTS.md` and `docs/IMPLEMENTATION_STATUS.md` are updated to describe the confirmed contracts. No offline-mutation rule, minimum OS version, supported language or release-acceptance criterion changes. Existing tests covering the affected data-layer functions were updated to assert the real wire contract instead of the previously-assumed one.
