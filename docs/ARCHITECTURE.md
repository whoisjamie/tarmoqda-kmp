# Architecture

## Modules

`composeApp` is a Kotlin Multiplatform library (`com.android.kotlin.multiplatform.library`) that owns shared UI entry points (`App()`) for Android and iOS. The `:app` module is the thin Android application (`com.android.application`) that owns the composition root: it wires `MainActivity`, constructs concrete repositories/data sources, and depends on `composeApp` plus every feature `data`/`domain` module directly. The iOS host wires `composeApp`'s exported `ComposeApp.framework` from Xcode. Core modules provide common result/error types, models, networking, database, preferences, security, design system, navigation, platform contracts, notifications and testing. Each feature is split by domain, data and presentation boundaries, except `feature:settings`, which has no `data` module (its state is derived from platform build metadata, not a remote/local data source).

Dependency direction is `presentation -> domain <- data`. Domain is pure Kotlin. Features never import another feature; the app connects them using callbacks and shared scalar IDs/models.

## Presentation

Every screen has a Root composable and a stateless Screen composable. Root injects its ViewModel and collects lifecycle-aware state. ViewModels expose immutable `StateFlow<State>`, accept sealed Actions and emit one-time Events. No generic base ViewModel is allowed.

## Data flow

UI observes Room-backed repository flows. A refresh fetches remote DTOs, validates/maps them, then updates Room transactionally. Room emits domain models to presentation. Expected errors use typed results. Platform APIs are common interfaces with Android/iOS implementations.

`core:database` owns Room entities, DAOs, schema exports and the generated database constructor. Feature data modules coordinate those DAOs with their remote sources and map serialized cache payloads at the feature boundary; database entities never escape to domain or presentation.

## Navigation and DI

Routes are Kotlinx-serializable objects/data classes containing scalar arguments. Each feature publishes a graph; `composeApp` wires cross-feature callbacks. Koin is the target DI mechanism, but composition is currently manual: `:app`'s `MainActivity` constructs concrete repositories directly and passes them into `App()`. Koin module wiring remains open engineering debt (see `docs/FINAL_REVIEW.md`).

Android intents and iOS `onOpenURL` submit raw URLs to a replayable shared dispatcher. The app shell consumes each URL once, resolves it through the core allowlist, navigates immediately only when authenticated, or keeps the latest valid scalar route in memory until sign-in succeeds. Platform shells never construct feature routes.

Build environment selection belongs to the platform composition root. Android reads generated BuildConfig fields; iOS reads an Info.plist value supplied by its Xcode configuration. Shared `ApiEnvironment.fromBuildValue` maps explicit development/staging values and treats missing or unknown input as production. Features and data modules cannot select environments.
