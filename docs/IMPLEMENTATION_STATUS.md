# Implementation status

## Current milestone

Core implementation and release-safety review complete. Next milestone: dedicated UI/UX and design-system improvement.

## Completed

- Product, migration, architecture, design, code, API, offline, security, test, platform, accessibility, performance and release contracts established.
- Initial ADR accepted.
- Reproducible Gradle 9.6.1 wrapper and pinned dependency catalog created.
- Android 24+/iOS 14+ Compose Multiplatform module created.
- Shared result/error, pagination, design theme, environment and localization foundations created.
- Android debug APK and iOS Simulator Kotlin compilation verified.
- Native SwiftUI iOS shell and generated Xcode project added; simulator app build verified.
- Typed serializable root routes and authentication-aware route classification added.
- Authentication domain contracts, field-level sign-in validation, ViewModel contract and redesigned localized login screen added.
- Authentication domain tests pass on Android and iOS Simulator.
- Ktor sign-in/sign-out remote data source and tolerant token-envelope mapping added.
- Session storage contracts and secure-session repository behavior added.
- API contract tests cover path, session persistence, malformed success and server-failed local logout on Android and iOS.
- Platform Ktor factories use OkHttp on Android and Darwin on iOS with shared JSON/timeouts/base URL policy.
- Android session values are AES-GCM encrypted with a non-exportable Android Keystore key.
- iOS access and refresh tokens use device-only Keychain items.
- Login ViewModel now performs server sign-in, prevents duplicate submission, preserves input, localizes typed failures and navigates only after confirmed success.
- Login ViewModel tests cover validation isolation and successful authentication events on Android and iOS.
- Session restoration gate opens protected navigation only when secure local session data exists; missing or unreadable sessions return to login.
- Session restoration tests pass on Android and iOS Simulator.
- Phone registration entry validates and normalizes nine local digits before requesting signup OTP.
- OTP verification uses six numeric digits, a three-minute countdown, locked resend, retry-safe errors and masked phone presentation.
- Typed routes carry only the phone scalar from phone entry to OTP and account creation.
- Signup OTP, verify and resend Ktor contracts are implemented with typed registered/invalid/expired/offline/rate-limit states.
- Registration ViewModel tests cover incomplete phone, normalized OTP request, countdown-gated resend and verified navigation.
- Account creation collects separate first/last name, validated username and an eight-character minimum password while preserving all input after failure.
- Username availability and create-account endpoints are implemented with typed unavailable/offline/rate-limit states.
- If account creation succeeds without tokens, the repository performs one explicit sign-in and persists the returned secure session.
- Account validation, ViewModel, availability and create-without-tokens fallback tests run on Android and iOS.
- Password recovery is a resumable phone → OTP → new-password wizard backed by the three documented recovery endpoints.
- Recovery enforces nine local phone digits, six OTP digits, countdown-gated resend, eight-character passwords and matching confirmation.
- Recovery completion returns to sign-in without persisting the OTP or password.
- Recovery endpoint and ViewModel journey tests run on Android and iOS.
- Shared Ktor bearer authentication now attaches access tokens to protected client requests and performs coordinated refresh/retry on 401 responses.
- Refresh accepts flat and nested token envelopes, persists rotated access/refresh tokens and retains the previous refresh token when rotation is omitted.
- Definitively rejected or malformed refresh responses clear secure session data and emit a typed expiry event; offline and server failures retain the session.
- Session expiry is observed by the application shell and clears the protected navigation stack without a redirect loop.
- Pure deep-link resolution allowlists Tarmoqda custom links and verified HTTPS hosts, validates scalar IDs and defers protected destinations until authentication.
- Refresh, invalidation, session-state and deep-link resolver tests pass on Android and iOS Simulator.
- Android now receives cold-start and warm `singleTop` deep links for the custom scheme and verified Tarmoqda HTTPS hosts.
- iOS registers the custom scheme, forwards SwiftUI URL events and declares Tarmoqda associated domains for universal links.
- A replayable shared dispatcher retains the latest raw URL, consumes it once and keeps only the latest valid protected route until authentication completes.
- The app shell delivers deferred job/conversation routes after sign-in and safely drops unsupported replacements.
- Dispatcher and resolver tests pass on Android and iOS; Android APK and native iOS Xcode builds pass with platform declarations enabled.
- Profile domain/data/presentation module boundaries are established without cross-feature dependencies.
- Candidate profile domain models separate basics, contact, experience, education, skills/languages/interests and job preferences from remote DTOs.
- A seven-section completion model reports section identifiers and rounded completion percentage without embedding display copy in domain code.
- `GET /resume/me` supports direct, `data` and `data.resume` envelopes, treats 404 as no resume, rejects missing stable IDs and maps authentication/offline/server failures to typed errors.
- Profile mapping deduplicates repeated skills, languages and interests while preserving server order.
- Completion and Ktor resume-contract tests pass on Android and iOS Simulator.
- Room 2.8.4 KMP with bundled SQLite 2.7.0 is configured for Android and iOS, with a committed version-1 schema export.
- The resume cache is keyed by authenticated account ID and stores payload plus freshness metadata without storing credentials.
- The offline-first repository observes Room, refreshes from the API, preserves cached content on offline failure, reports refreshing/offline/stale/last-updated state and supports account-scoped clearing.
- Repository tests verify account isolation and cached-profile retention during offline refresh on Android and iOS.
- AGP was upgraded to 9.0.1 (Kotlin 2.4.10, Gradle 9.6.1). Every core/feature module was migrated from `com.android.library` + `kotlin.androidTarget()` to the new `com.android.kotlin.multiplatform.library` plugin with a `kotlin.androidLibrary {}` block, since AGP 9 no longer supports applying `com.android.library`/`com.android.application` in the same module as `kotlin.multiplatform`. `composeApp` was split into a thin `:app` Android application module (owns `MainActivity`, the manifest, and the composition root) and the `composeApp` KMP library module (owns the shared `App()` UI, unaffected on iOS).
- Android and iOS now construct the Room database with bundled SQLite in platform-appropriate persistent locations and background query contexts.
- Secure sessions persist the backend user ID as the cache-isolation key and preserve it across token rotation and session restoration.
- Logout and unrecoverable refresh invoke app-provided Room cleanup before exposing unauthenticated or expired session state; tests verify both paths.
- Bearer authentication now covers protected resume/interview/messaging/upload endpoints while excluding public and authentication-entry routes.
- The first localized profile overview is reachable from Home and renders initial loading, cached content, empty, refreshing, offline, stale and retryable error states.
- The overview presents a semantic completion indicator and the seven missing profile sections in Uzbek, Russian and English.
- Profile overview ViewModel tests cover cached offline content and retry recovery on Android and iOS.
- Guarded profile mutation contracts now cover basics, contact, complete skills/languages/interests snapshots, job preferences, experience and education.
- Mutation inputs are normalized and locally validated; invalid salary ranges and non-positive delete indexes never reach the backend.
- Experience and education delete requests use verified one-based indexes, while confirmed writes perform a best-effort Room refresh without turning cache-refresh failure into a duplicate-write risk.
- Ktor contract and repository tests verify every profile mutation path, request shape, full-array preservation, normalization and preflight validation on Android and iOS.
- Localized Basics and Contact Compose editors are wired through protected typed routes from the profile overview.
- Editor ViewModels initialize from Room, preserve active drafts across cache emissions and failed saves, prevent duplicate submissions, expose field-level basics validation and map failures to safe Uzbek, Russian and English recovery copy.
- Basics and Contact editor tests cover cache hydration, draft protection, validation without network traffic and offline failure retention on Android and iOS.
- The protected Skills editor manages skills, languages and interests as one atomic snapshot, deduplicates entries case-insensitively, commits pending text on save/group change and never drops untouched collections.
- Basics, Contact and Skills toolbar-back actions now require localized confirmation before discarding an active draft.
- Skills tests cover complete-snapshot preservation, pending-input commit and deduplication on Android and iOS.
- Experience and Education now have protected localized add/remove screens that reflect the backend's append/delete capability without presenting unsupported edit semantics.
- Required fields are validated before networking; mutation buttons lock while pending, offline failures preserve drafts and removals require a named irreversible-action confirmation before sending the verified one-based index.
- Timeline editor tests cover preflight validation, offline draft retention and confirmed one-based deletion on Android and iOS.
- Adaptive shared date pickers now populate experience/education epoch timestamps, hide the end date for current roles and enforce chronological ranges in both presentation and repository layers.
- The protected Job Preferences editor supports the four verified backend job types, numeric UZS salary bounds and remote preference while preserving unexposed field/region ID arrays.
- Cross-platform Compose back interception routes Android system back and iOS back gestures through the same localized unsaved-draft confirmation used by toolbar navigation.
- Profile/resume is now a complete offline-first vertical slice across overview, all seven sections, guarded mutations, typed errors, localization, navigation and Android/iOS tests.
- Jobs is split into independent domain/data/presentation modules with no feature-to-feature dependencies.
- Public search and detail contracts validate stable IDs, unwrap documented envelopes, parse normalized pagination, reject malformed successful responses and map HTTP/offline/serialization failures to typed errors.
- The authenticated Home destination now prioritizes job search with a 350 ms cancellable debounce, retained query state, stale-response protection, result counts, stable-key lists, paginated deduplication and visible load-more retry.
- Typed job-detail navigation loads by scalar ID and provides localized removed-job and retry states; Profile remains directly reachable from Home.
- Android/iOS contract and ViewModel tests cover query construction, envelope parsing, malformed detail, latest-query wins and cross-page deduplication.
- Room schema v2 adds normalized public job-page and stable-ID detail caches through a non-destructive v1→v2 migration on Android and iOS.
- Offline search falls back only for offline, timeout and server failures, exposes cached/stale metadata, retains pagination and refuses to hide authorization or contract errors.
- Home now surfaces profile completion, full-time/remote filters, localized salary ranges, offline/stale banners and stable-key job cards.
- Offline repository tests verify normalized cache reuse, staleness and authorization-safe fallback behavior.
- Home now includes authenticated recommendations with explicit profile-completion recovery, retry and offline states instead of hiding recommendation failures.
- Saved jobs use normalized pagination, stable-ID deduplication, optimistic removal with rollback, and account-scoped Room v3 storage cleared on logout/session invalidation.
- Public company profiles combine verified company detail and active-job contracts, support removed/error/empty states, navigate using scalar IDs and fall back to account-independent cached snapshots during offline/server failures.
- Job-detail cards link consistently into company profiles, while company jobs link back to job detail without passing mutable models through navigation.
- Room v3 is a non-destructive migration adding company and user-job caches; cached detail fidelity now includes screening questions.
- Android/iOS contract tests cover recommendation/saved paths, save/unsave methods and combined company responses; Android APK and iOS Kotlin compilation pass.
- Applications are split into domain/data/presentation modules with no feature-to-feature dependencies; composition maps job questions at the app boundary.
- Job detail now exposes eligibility before submission, preserves screening answers in the active ViewModel, blocks missing required answers and prevents repeated submission while pending or complete.
- HTTP conflict is the stable duplicate-application signal; submission success is shown only after server acknowledgement and routes directly to application tracking.
- Application tracking supports stage filters, pagination deduplication, explicit load-more errors, removed-job fallback, answer review and a truthful derived progression without invented history timestamps.
- Withdrawal is available only for applied/screening stages, requires destructive confirmation, locks while pending and updates only after server confirmation.
- Room v4 non-destructively adds account-isolated application page/detail caches with stale/offline presentation and complete logout/session cleanup; submission and withdrawal are never queued.
- Application endpoint and Apply ViewModel tests cover pagination, conflict mapping, stage preflight, required answers, draft retention and successful acknowledgement.
- Interviews are split into independent domain/data/presentation modules and load the protected verified `GET /interview/mine` contract without cross-feature dependencies.
- Interview parsing accepts the documented list, `interviews` and `items` shapes, validates stable IDs/timestamps, deduplicates records and rejects unknown successful envelopes instead of presenting false empty state.
- Room v5 adds a non-destructive account-scoped interview snapshot cache with ten-minute freshness, safe offline/server fallback and complete session cleanup.
- The localized interview timeline groups upcoming, past and cancelled entries in the device timezone and displays the timezone identifier explicitly.
- Interview detail exposes meeting, phone, directions, company and calendar actions only when their payload and lifecycle state are valid; missing video links receive an explicit user-safe warning.
- Android delegates calendar insertion to the system calendar. iOS advertises no calendar capability until EventKit permission and insertion are integrated, so unsupported UI is hidden rather than failing after a tap.
- Interview domain and Ktor contract tests pass on Android and iOS; Android APK, iOS Kotlin and native iOS host builds are verified.
- Notifications are split into domain/data/presentation modules and implement the verified paginated messaging-notifications REST contract.
- Notification parsing accepts arrays and documented `notifications`/`items` envelopes, requires stable IDs, normalizes pagination and rejects unknown successful shapes.
- Room v6 non-destructively adds account/filter/page notification caches with five-minute freshness, offline/server fallback and session cleanup.
- The localized Notification Center provides all/unread filters, stable-key pagination, visible load-more failures, cached/stale states, unread counts and one-action acknowledgement copy.
- Mark-read, mark-all-read and delete are optimistic but server-confirmed; failed operations restore the exact previous collection and expose a localized recovery message.
- Notification destinations are allowlisted and scalar-validated before navigating to jobs, applications, interviews or conversations; the Notification Center itself is a protected deep-link destination.
- Notification domain, endpoint, navigation and controller tests pass on Android and iOS; Android and iOS Compose builds are verified.
- Messaging is split into domain/data/presentation modules and implements the verified list, send, read and archive REST contracts.
- Conversation parsing validates stable IDs, accepts documented list envelopes, deduplicates and orders by latest known message while rejecting unknown successful shapes.
- Room v7 adds a non-destructive account-scoped conversation cache with five-minute freshness, offline/server fallback and complete protected-data cleanup.
- Active and archived conversation states, unread counts, removed/empty/error/offline states and confirmation-protected archive rollback are localized in Uzbek, Russian and English.
- Chat navigation passes only a conversation ID and reloads from the repository; the screen truthfully explains that the backend exposes only the last message and never fabricates history.
- Drafts and session messages survive refresh inside the active ViewModel. Sends receive stable local keys, pending/failed/sent states, cancellation and retry; only a stable server message ID is treated as delivery acknowledgement.
- Offline cached chat disables send/retry until refresh succeeds, mark-read synchronization failure remains visible, and cancellation propagates through structured concurrency.
- Messaging endpoint, delivery state, acknowledgement, retry, archive rollback and protected-route tests pass on Android and iOS; Android and iOS Compose builds are verified.
- Settings is a protected typed destination reachable from the search-first Home quick actions.
- The localized settings screen covers device-managed language and appearance, privacy, terms, support email, safe diagnostics, version/build metadata and confirmed logout.
- Logout communicates its cache effect, cannot be triggered without confirmation, clears every user-scoped Room table and secure session, then replaces the protected navigation stack with sign-in.
- Diagnostic output is generated from an allowlisted model containing only app version/build, platform, environment and session presence; tests reject common sensitive-data labels.
- Android and iOS platform actions now expose safe email and application-settings launchers without adding runtime permissions.
- Notification-preference toggles are wired live against `PUT /client/me`'s `settings.notifications`. Account deletion (`DELETE /client/me`) is now confirmed and wired: Settings shows a destructive confirmation dialog, and a successful deletion tears down the local session exactly as logout does.
- Tarmoqda theme now follows the device light/dark preference by default while retaining the shared brand palette.
- Settings domain, presentation-state, navigation and both-platform compilation tests pass; Android APK and iOS Kotlin compilation are verified.
- Android build types now use separate application IDs (`.dev` for debug), visible development version suffixes and build-generated API environment values; release defaults to production and unknown values fail closed to production.
- iOS Debug and Release independently define development/production environments and bundle identifiers. Settings reads version, build and environment from the installed platform build instead of hard-coded UI values.
- Android release enables code/resource shrinking; the first optimized unsigned APK is approximately 7 MB versus the 20 MB debug APK.
- A repository architecture gate rejects cross-feature dependencies, hard-coded production endpoints outside the environment boundary, credential-like source text and raw console logging.
- `scripts/verify.sh` covers architecture checks, all shared tests, debug/release Android builds, iOS compilation and native Debug/Release simulator builds. No GitHub Actions workflow is configured yet; `scripts/verify.sh` is run locally (see `docs/TESTING.md`).
- Final review added cancellation propagation to every network repository, endpoint path-ID/pagination preflight, immediate-local logout, legacy token-only account-scope repair, Android backup/cleartext restrictions and iOS backup-excluded cache storage.
- `docs/FINAL_REVIEW.md` records verified guarantees, external release blockers, engineering debt and the contract boundary for the upcoming UI/UX phase.
- Room schema reached v8: `pending_mutations` backs `OfflineSyncManager`, a safe offline mutation queue wired into messaging and notifications data sources.
- Dependency injection migrated to Koin: one data/presentation module per feature, assembled via `initKoin` in each platform's composition root (`TarmoqdaApplication` on Android, `MainViewController` on iOS). `App()` is now a zero-parameter composable.
- Home now shows an application/interview activity summary (active applications, upcoming interviews) alongside the existing notification/message badges. Computed client-side from the already-loaded `ApplicationsRepository`/`InterviewsRepository` data rather than `/client/dashboard` — that endpoint's `totalApplications` counts every stage including hired/rejected/withdrawn, and it exposes no interview data at all, so it couldn't have produced this summary correctly on its own.
- The Home badges/messages count both now read from the backend's lightweight combined polling endpoint (`GET /messaging`) instead of full paginated/list fetches.
- Backend API contract sync: fixed the message timestamp DTO field (`sentAt` never matched the wire's `createdAt`, so conversations sorted by last-message time were effectively unordered), added `GET /messaging/{id}/messages` paginated thread history to the chat screen (with a "load earlier messages" affordance) replacing the single-`lastMessage` seed, corrected duplicate-application detection (the backend sends `400` with a message marker, never `409`), wired account deletion (`DELETE /client/me`) and push-token removal on sign-out (`DELETE /client/me/push`), both previously unconfirmed/unwired, and corrected the stale settings-merge doc comment (`PUT /client/me` now merges `settings` field-by-field rather than replacing it).

## In progress

- No core implementation task is active. UI/UX, brand assets and device evidence form the next approved phase.

## Next

- Generate and review production Android adaptive/monochrome and complete opaque iOS icon assets plus branded launch backgrounds.
- Add Compose UI tests for login accessibility, errors and keyboard layouts.
- Add company search and safe native external contact actions.
- Expand filters to named region/field lookup values and sorting only when backend contracts are confirmed.
- Add profile overview Compose tests for 200% text, offline/error semantics and compact screens.

## Known external blockers

- Verified HTTPS/universal-link activation requires hosted Android Asset Links and Apple App Site Association files for the development/staging/production application identifiers.
- Production authenticated smoke coverage requires dedicated credentials and platform signing/Firebase configuration.
- Native Socket.IO authentication, history reconciliation and acknowledgement require a confirmed backend event schema; REST-only chat remains explicit until then.
- iOS calendar insertion requires signed-host EventKit permission UX and native integration; the capability remains disabled until it can be tested on device.
