# ADR 0002: iOS 15 minimum deployment target

Status: Accepted

Supersedes: the iOS 14 minimum in ADR 0001. All other decisions in ADR 0001 remain accepted.

## Decision

Support iOS and iPadOS 15.0 or later. Keep the checked-in Xcode project and its Ruby generator aligned to `IPHONEOS_DEPLOYMENT_TARGET = 15.0`, and fail the architecture gate when either drifts.

## Rationale

Kotlin 2.4 raises the default supported iOS target from 14.0 to 15.0. The generated Kotlin/Native Compose framework is consequently marked with a 15.0 minimum, while the prior Xcode 14.0 target produced a linker compatibility warning and claimed support below the toolchain's tested floor.

One bundled ICU data object is marked 18.5 by the toolchain. It contains data rather than an application runtime entry point, and the complete Debug and Release applications link successfully for iOS 15. Raising the product minimum to 18.5 solely to suppress that object-level warning would remove support without an authoritative runtime requirement.

## Consequences

iOS 14 devices cannot install this KMP application. The app remains within Kotlin/Native's supported and tested iOS range, Xcode no longer links the main Compose framework below its declared minimum, and release verification continues to expose any remaining dependency-level warnings.
