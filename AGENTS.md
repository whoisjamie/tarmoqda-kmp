# Binding repository instructions

These instructions apply to every file under `TarmoqdaKMP/`.

1. Never edit the parent Flutter project unless the user explicitly authorizes that separate work.
2. Before editing, read `app.md`, `docs/ARCHITECTURE.md`, `docs/MIGRATION.md`, `docs/DESIGN_SYSTEM.md`, `docs/API_CONTRACTS.md`, `docs/OFFLINE_AND_SYNC.md`, `docs/SECURITY.md`, `docs/TESTING.md` and `docs/IMPLEMENTATION_STATUS.md`.
3. Authority order is production backend contract, `app.md`, accepted ADRs, subsystem documentation, Flutter historical reference, then local assumptions.
4. Feature presentation depends on its domain contract and shared presentation/design modules. Feature data depends on its domain contract and shared data modules. Features never depend on other features.
5. Composables render immutable state and emit actions. They contain no network, persistence or business logic.
6. Keep remote DTOs, Room entities, domain models and UI models separate. Map explicitly at layer boundaries.
7. Use typed `Result` and `DataError`; expected failures must not escape as exceptions or raw strings.
8. Use Tarmoqda design tokens/components. Promote a pattern to the design system before duplicating it.
9. Pass scalar IDs through navigation. A destination loads its own state.
10. Never log or cache passwords, OTPs, raw tokens, cookies, phone numbers, message content or private file paths.
11. Add or update tests with each behavior change. Update parity and implementation-status documents in the same change.
12. Record significant or irreversible technical decisions as ADRs. Accepted ADRs are not rewritten; supersede them with a new ADR.
13. Do not add alpha, beta, RC, EAP or development repositories/dependencies without explicit approval. The Compose Material artifact bundled by the approved stable CMP release is the documented exception.
14. Do not silently change API contracts, minimum OS versions, supported languages, offline mutation rules or release acceptance criteria.
15. Before handing off a release-facing change, run `./scripts/check_architecture.sh` and the relevant targets from `./scripts/verify.sh`; never weaken a gate merely to make CI green.
