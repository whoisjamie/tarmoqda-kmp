# ADR 0006: Revert AGP to 9.1.0 for Android Studio IDE compatibility

Status: Accepted

## Decision

Pin `agp` back to `9.1.0` in `gradle/libs.versions.toml` (from `9.3.0`), keeping Kotlin at `2.4.10`
and Gradle at `9.6.1` unchanged.

## Rationale

The developer's installed Android Studio rejects the project at sync time: *"The project is
using an incompatible version (AGP 9.3.0) of the Android Gradle plugin. Latest supported version
is AGP 9.1.0."* This is Android Studio's own IDE-level compatibility ceiling — a different axis
from whether the project builds — and it blocks opening/syncing the project in the IDE at all,
which is the actual, immediate problem, not a build failure.

AGP 9.3.0 was originally chosen specifically because, per `docs/IMPLEMENTATION_STATUS.md`'s prior
entry, it brought "the optimized Android build onto an R8 version that understands Kotlin 2.4
metadata" — implying AGP 9.1.0's bundled R8 might not, and might therefore warn or fail during
release minification. That reasoning did not reproduce: this revert was verified, not assumed.

## Verification

With `agp = "9.1.0"` and `kotlin = "2.4.10"` unchanged:

- `:app:assembleDebug` — succeeds.
- `:app:assembleRelease` (R8 minification, resource shrinking) — succeeds, with **zero** R8,
  metadata, or "unrecognized"-class warnings in the build log (checked explicitly, not just build
  success — the only warning present in either build is Gradle's own generic "deprecated features
  incompatible with Gradle 10" notice, unrelated to Kotlin metadata).
- `scripts/check_architecture.sh` — passes.
- Full shared `testAndroidHostTest` suite — passes.
- `:composeApp:compileKotlinIosSimulatorArm64` — unaffected, as expected (AGP governs the Android
  build only).

## Consequences

- `docs/RELEASE.md`'s pinned-AGP statement and `docs/IMPLEMENTATION_STATUS.md`'s changelog entry
  are updated to `9.1.0` and record this verification, rather than leaving a stale `9.3.0` release
  criterion silently contradicted by the version catalog (per `AGENTS.md` rule 14).
- If a real R8/Kotlin-2.4-metadata warning or failure does surface later — this ADR did not
  exhaustively probe every code path, only this project's actual release build — re-upgrading AGP
  is the known fix; check here first rather than re-deriving the reasoning from scratch.
- No other version (Kotlin, Gradle, Compose) changed. No API contract, offline-mutation rule,
  minimum OS version, or supported language changed.
