# AGENTS.md

## Repo state: Android project (Kotlin, Android-first/only)

Robin is a privacy-first visual journal / contextual assistant for Android. The
implementation follows **PLAN.md** (development pipeline, Gruppo A = MVP phases 0–8,
strict order). SPECS.md v3.0 is the source of truth for *semantics*, with the
paired-device/desktop subsystems marked **[FROZEN]** (§3, §4, §5.3, §5.5, §6, §8 —
reference design only, PLAN.md Gruppo C). OLD_SPECS.md is superseded, reference only.

## Phase gate rule (user-mandated)

The **Test list of each phase must be implemented and green before the next phase
starts** (PLAN.md §3/§8). Do not skip ahead.

## Stack

- Kotlin 2.5, Jetpack Compose (Material 3), single-activity + Navigation Compose
- Room + SQLCipher (mandatory at rest), key held in Android Keystore
- Koin DI, kotlinx.serialization, kotlinx-datetime
- Tests: JUnit Jupiter + kotest (property-based), Robolectric, Compose UI test
- Lint: ktlint + detekt (`config/detekt/detekt.yml`)
- Gradle (JDK 21), version catalog in `gradle/libs.versions.toml`

## Commands

- `./gradlew assembleDebug`
- `./gradlew test` (JVM unit + property tests)
- `./gradlew connectedDebugAndroidTest` (instrumented, device/emulator)
- `./gradlew ktlintCheck detekt`

## Module map

- `:core:model` — pure JVM. `Protocol.kt` = single source of truth for
  `PROTOCOL_VERSION` / `SCHEMA_VERSION` (both `"2.0"`).
- `:core:sync` — pure JVM. VectorClock, OrSet (CRDT OR-Set), Merge primitives
  + kotest property suites.
- `:core:data` — Room + SQLCipher, DAOs, repositories.
- `:core:capture` — screenshot/ingestion pipeline.
- `:app` — Compose UI, overlay, services. Package root: `com.contextos.app`.

## Architecture invariants (do not violate)

- Phone APK has **no `INTERNET` permission**. No cloud, no telemetry. (STT model
  distribution is Gruppo B: bundled or SAF-import only — never a download.)
- Conflict resolution is **vector-clock based, never wall-clock**. Tie-break =
  MAIN_DEVICE authority. Entries are never deleted; collection membership is a
  CRDT OR-Set (`entry_collection_xref`, tombstones only, no DELETE).
- Repositories enforce `vc_bump` atomically on every entries/notes write.
- **SQLCipher is mandatory**; `robin.debug.insecure_no_encryption` exists for
  CI/emulator only and logs a loud warning.
- `:core:model` and `:core:sync` must not import `android.*`.
- Sync/merge logic is pure functions, property-tested; DB/HTTP layers are thin
  adapters. The wire protocol (§4, frozen) remains the reference for any future
  Gruppo C revival.
