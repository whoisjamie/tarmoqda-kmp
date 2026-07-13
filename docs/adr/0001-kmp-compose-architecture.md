# ADR 0001: Kotlin and Compose Multiplatform architecture

Status: Accepted

## Decision

Build Android 24+ and iOS 14+ from shared Kotlin business/data layers and shared Compose Multiplatform UI. Use feature-first clean boundaries, Ktor, Room KMP, DataStore, Koin, typed navigation and native adapters for secure storage, push and Socket.IO.

## Rationale

Android and iOS KMP/CMP are stable and actively maintained. Shared UI maximizes consistency while platform contracts retain native behavior where it matters. Official or frequently maintained libraries are preferred, and local data as source of truth supports unreliable connectivity.

## Consequences

The team must maintain Kotlin/Native and Xcode build knowledge. Unsupported native SDKs require small platform adapters. Flutter is retained independently until replacement acceptance succeeds.

