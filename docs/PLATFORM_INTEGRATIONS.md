# Platform integrations

Common interfaces cover secure storage, push, realtime connection, connectivity, image/file selection, calendar, maps, browser, phone/email, permissions, haptics, system UI and app lifecycle.

Android uses Android Keystore for secure storage today; Firebase Messaging/WorkManager and a Socket.IO client are not yet integrated (see "Realtime messaging" below and `docs/FINAL_REVIEW.md`). iOS uses Keychain for secure storage; APNs through Firebase Messaging and a native Socket.IO client are likewise not yet integrated. Shared code owns policy and state; platform code owns SDK calls.

All platform callbacks are converted into typed common events. Terminated notification routes are held until session restoration completes.

## Deep links

Android uses `singleTop` intent delivery for the `tarmoqda` custom scheme and verified HTTPS hosts `tarmoqda.uz` and `www.tarmoqda.uz`. Both cold-start intent data and `onNewIntent` are forwarded as raw strings to shared code.

iOS registers the `tarmoqda` URL scheme, forwards SwiftUI `onOpenURL` events to shared code, and declares `applinks:tarmoqda.uz` plus `applinks:www.tarmoqda.uz` associated domains. Universal-link activation still requires matching Apple App Site Association files and production signing configuration on those domains.

Shared code owns allowlisting, ID validation, authentication deferral and one-time consumption. Unknown or malformed destinations never reach a repository or protected screen.

## Realtime messaging

The shared delivery model already distinguishes pending, acknowledged and failed messages and deduplicates acknowledgements by stable server ID. Native Socket.IO adapters are intentionally disabled because the production contract does not yet document socket origin/path, authentication rotation, history events, client idempotency keys or acknowledgement payloads. REST sending is authoritative until those fields are confirmed; no UI labels a pending message as delivered.

## Interview actions

Shared interview UI validates browser, phone and address values before delegating to `ExternalActions`. Android uses system intents for meeting links, the dialer, maps and calendar insertion. iOS uses capability-checked browser, phone and Apple Maps URLs. Calendar creation is intentionally not advertised on iOS until a signed host integrates EventKit permission education, authorization and event insertion; the shared UI reads the platform capability and hides unsupported actions.
## Settings and external actions

Privacy and terms open only the fixed Tarmoqda HTTPS destinations. Support uses a `mailto:` handoff and language/appearance help opens the operating-system application settings. These actions request no runtime permission and return a failure result if the platform has no handler. Account deletion and notification preferences remain capability-disabled until their production endpoint contracts are verified.
