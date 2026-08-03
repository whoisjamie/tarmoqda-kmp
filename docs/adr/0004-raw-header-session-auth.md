# ADR 0004: Sessions travel as raw JWTs in custom headers, not `Authorization: Bearer`

Status: Accepted

## Decision

The backend has no `Authorization: Bearer` support anywhere in its API (confirmed against
`tarmoqdaapi`'s `src/shared/auth.middleware.ts`, which reads `req.headers.access` /
`req.headers.refresh`, falling back to `Access`/`Refresh` cookies — never `Authorization`). Every
protected request must instead carry:

- `access: <accessToken>` — the session access token, on protected requests.
- `refresh: <refreshToken>`, `mobile: 1` and `deviceid: <id>` — on `POST /refresh`.
- `deviceid: <id>` — on every session-bound request. The backend's `check`/`refreshToken`
  middleware binds a token to the `deviceid` active when it was minted and rejects a mismatch
  with `403 DEVICE_MISMATCH`.

`core/network/PlatformHttpClient.kt` previously used Ktor's `Auth { bearer { ... } }` plugin
unmodified, which unconditionally sends `Authorization: Bearer <token>` and never sent a
`deviceid` header at all. Against the real backend this meant sign-in succeeded (tokens are
returned as plain JSON with no cookies set on `/client/auth/mobile/signin`) but every subsequent
authenticated request — profile, jobs, applications, interviews, messaging, notifications,
settings, uploads — received `401 NO_TOKEN`. `AuthenticatedHttpClientTest.kt`'s `MockEngine`
asserted the client's own `Authorization: Bearer` header, so it validated internal
self-consistency rather than the real contract, and this went undetected because no authenticated
smoke test had been run against the live backend (a documented open item in
`docs/FINAL_REVIEW.md`).

The fix keeps Ktor's `Auth`/`bearer{}` plugin for its single-flight refresh and retry-on-401
orchestration (`loadTokens`, concurrent-401 dedup, automatic retry), but:

- Changes the `refreshTokens{}` callback to `POST /refresh` with the real `refresh`/`mobile`/
  `deviceid` headers instead of `Authorization: Bearer`.
- Installs a second client plugin (`createClientPlugin` using Ktor's public `Send` hook — the same
  mechanism Ktor's own `Auth` plugin is built on) after `Auth`, which translates whatever
  `Authorization: Bearer <token>` header `Auth` already attached into the real `access` header,
  and attaches `deviceid` from a new `DeviceIdStorage` (`core/security`) to every request.

A self-generated, locally persisted UUID is used for `deviceid` (`AndroidDeviceIdStorage`,
`IosDeviceIdStorage` — plain `SharedPreferences`/`NSUserDefaults`, not sensitive) rather than
capturing the backend's `Set-Cookie: DID` value, because sending our own value from the first
request removes any dependency on cookie-jar persistence across app restarts.

## Rationale

Reimplementing Auth's refresh/retry/single-flight state machine from scratch to use the correct
header names outright was considered and rejected as higher-risk: that machinery is exactly the
part Ktor has already tested, and duplicating it invites subtle concurrency bugs. Translating the
header immediately before it leaves the client, in one place, keeps every existing call site
(`KtorAuthRemoteDataSource` and every feature data source) unchanged.

## Consequences

`docs/API_CONTRACTS.md`'s "Session refresh" section is updated to describe the real header scheme.
`AuthenticatedHttpClientTest.kt` now asserts `access`/`refresh`/`deviceid`/`mobile` headers instead
of `Authorization: Bearer`. `platformHttpClient(...)` gained a `deviceIdStorage` parameter, wired
through Koin in both platform `AppDiModules`. No API contract, offline-mutation rule, or minimum
OS version changes.
