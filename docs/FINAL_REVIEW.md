# KMP implementation review

Review date: 2026-07-13. Scope: all KMP Gradle modules, common/platform source sets, Android manifest/resources, iOS host/configuration, Room schemas, API implementations, navigation, tests, documentation and release automation. The Flutter source was reference-only.

## Reviewed and accepted

- Module direction follows `presentation -> domain <- data`; the automated gate rejects cross-feature dependencies.
- Authentication, OTP registration, recovery, refresh, protected navigation and logout use typed state and secure platform storage.
- A missing backend user ID is repaired with a persisted opaque local account scope, preventing authenticated-but-unscoped cache access.
- Logout clears local credentials before best-effort remote invalidation and clears every user-scoped Room table without waiting for the network.
- Public jobs, recommendations, saved jobs, companies, profile/resume, applications, interviews, REST notifications and REST messaging implement the currently verified contracts.
- Path identifiers and pagination bounds are validated before endpoint construction. Repository cancellation propagates instead of becoming a user-visible unknown error.
- Room schema versions 1–7 and non-destructive migrations are committed. User-scoped records are keyed and cleared on logout, account change or unrecoverable refresh failure.
- Android Keystore/iOS Keychain protect sessions. Android backup/device transfer is excluded, cleartext is disabled, and the iOS database lives in backup-excluded Application Support rather than Documents.
- Deep links use an allowlist, scalar IDs and authentication deferral. Unknown hosts, routes and IDs cannot open protected data.
- Debug and release identifiers/environments are separated. Missing environment configuration fails closed to production. Android release shrinking and native iOS Release builds pass.
- Uzbek, Russian and English resources exist for implemented feature screens. Raw exceptions and backend payloads are not rendered.

## Not production-accepted yet

These are explicit remaining deliverables, not hidden implementation assumptions:

1. Native FCM/APNs registration, delivery, badge and permission UX require Firebase/signing configuration and confirmed push-token/preferences contracts.
2. Socket.IO connection/authentication/history/acknowledgement remains disabled until the backend event schema is confirmed. REST messaging is intentionally truthful about history and delivery.
3. Avatar upload is not implemented because the upload resource shape, multipart field, allowed types/limits and returned identifier contract are not confirmed.
4. Account deletion and notification preferences remain disabled until production endpoint availability and response contracts are verified.
5. Production signing, associated-domain files, store metadata, privacy review, crash provider and dedicated smoke credentials are external release inputs.
6. TalkBack/VoiceOver, 200% text, compact-device, low-memory, offline restart and timezone matrices need physical/simulator execution and recorded evidence.
7. Startup, frame timing, Room latency, image memory and reconnect budgets are documented but not yet measured on baseline devices.

## Amendment 2026-08-03

This review is a point-in-time record and its findings above are preserved as written. The following items have changed since the 2026-07-13 review date; `docs/IMPLEMENTATION_STATUS.md` and `docs/PARITY_MATRIX.md` are authoritative for current state.

- Item 3 is resolved for upload. Avatar upload is implemented end to end across `ProfileRepository.uploadAvatar`, `KtorProfileRemoteDataSource` (`POST upload/img/avatar`) and the Profile overview screen. Avatar *removal* is also implemented client-side but is blocked by a backend path-comparison defect recorded under known external blockers in `docs/IMPLEMENTATION_STATUS.md`.
- Item 4 is resolved. Account deletion (`DELETE /client/me`) and notification preferences (`PUT /client/me` under `settings.notifications`) are wired and enabled; the Settings delete row is gated behind a destructive confirmation and `SettingsCapabilities(accountDeletion = true)`. See ADR 0003.
- Item 2 is partially resolved. Paginated conversation history (`GET /messaging/{id}/messages`) is implemented per ADR 0003; only the realtime Socket.IO transport remains blocked on a confirmed backend event schema.
- Item 1 remains open but push is now code-complete on both platforms (ADR 0005), pending external configuration only: Android FCM/Crashlytics is inert without `google-services.json`; iOS's `FirebaseMessaging`-via-SPM integration and `AppDelegate` registration are inert without `GoogleService-Info.plist`, and cannot be verified end-to-end without an Apple Developer Program account for a real APNs entitlement.

## Engineering debt before long-term scale

- Composition is currently manual in platform entry points; documented Koin graph verification remains unfinished. Gradle convention-plugin migration is complete: build-logic plugins are applied across every core/feature module, and the project is migrated to AGP 9's `com.android.kotlin.multiplatform.library` plugin with `:app` split out as the Android application entry point.
- DataStore-backed user preferences are absent because language/theme currently follow the device and server preferences are gated.
- Room v8's `pending_mutations` table is retained only to drain rows written by earlier builds. The compatibility manager preserves unhandled and failed work, while current messaging and notification mutations remain server-confirmed and use exact optimistic rollback on failure.
- The design system currently provides theme tokens but too few reusable production components. Several screens duplicate toolbars, error/loading treatment and compact one-line composables.
- Compose UI/golden tests, centralized accessible feedback/live regions, image loading/caching and global redacted crash capture remain incomplete.
- Development and staging currently resolve to the production API host because distinct backend hosts have not been provided. Build identity is separated, but test accounts must be non-personal.

## UI/UX phase boundary

The next phase may redesign navigation, screen hierarchy, components, copy, feedback, responsive layouts, accessibility semantics and brand assets. It must not change verified endpoint behavior, offline mutation safety, session clearing, route guards or capability gates without updating contracts/tests first.
