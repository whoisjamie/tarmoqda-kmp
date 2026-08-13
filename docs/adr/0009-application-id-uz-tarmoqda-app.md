# ADR 0009: Application identifier `uz.tarmoqda.app`

Status: Accepted

## Decision

The Android applicationId and the iOS bundle identifier are `uz.tarmoqda.app`, with `.dev` appended
for debug builds. This replaces the scaffold-era `uz.tarmoqda.tarmoqda.kmp` / `.dev` before the
first store upload.

## Context

The project was generated with `uz.tarmoqda.tarmoqda.kmp`, which repeats the vendor segment and
names the implementation technology. That identifier was never published. The `:app` module
namespace was already `uz.tarmoqda.app`, so the applicationId and the namespace disagreed.

An applicationId is permanent once an app is published: Google Play keys the listing, its reviews,
its install base and its signing on that string, and it can never be changed. The same is true of an
iOS bundle identifier once an App Store record exists. The only moment this is free is before the
first upload.

## Rationale

**Why change it at all.** "kmp" describes how the app is built, not what it is; a user-visible
permanent identifier should not encode a framework choice that may outlive its relevance. The
doubled `tarmoqda.tarmoqda` was an artefact of the generator, not a decision.

**Why now.** This is the last moment it costs nothing. After the first Play upload the identifier is
immutable, and correcting it would mean publishing a second listing and migrating users by hand.

**Why iOS too.** iOS has no store record yet either, and leaving the two platforms on different
naming schemes would guarantee the same correction is faced again later under worse conditions.

**Why this does not claim the Flutter app's identifier.** The existing Flutter production app keeps
its own identifier. Per `docs/RELEASE.md`, replacing it is gated on acceptance, signing, domain
association and rollback readiness, and remains a separate decision from naming this build.

## Consequences

- **Firebase must be re-registered.** `google-services.json` is keyed by package name. The existing
  file has clients for `uz.tarmoqda.tarmoqda.kmp` and `.dev` only, so it no longer matches. Both
  `uz.tarmoqda.app` and `uz.tarmoqda.app.dev` must be registered in the `tarmoqda-b7b58` Firebase
  project and a fresh file downloaded. The same applies to `GoogleService-Info.plist` on iOS.
- **The Gradle Firebase guard now checks content, not just presence.** The google-services plugin
  fails the build outright when the file carries no client for the applicationId, which would break
  every local build in the window between renaming and updating the console. A stale file is
  therefore treated like a missing one — warn loudly and skip Firebase — while the release workflow
  rejects it outright, so a production tag still cannot ship with push and crash reporting silently
  disabled.
- **Any App Links `assetlinks.json` must carry the new identifier**, alongside the release signing
  certificate fingerprint.

## Alternatives considered

**Keep `uz.tarmoqda.tarmoqda.kmp`.** Rejected: it would permanently encode a generator artefact and
a framework name into the one string that can never be corrected.

**Claim the Flutter app's production identifier now.** Rejected here as out of scope — that is a
migration decision with rollback consequences, gated separately in `docs/RELEASE.md`.
