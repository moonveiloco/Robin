# Robin

Robin is a privacy-first visual journal for Android. The idea: capture the context of
whatever is on screen through an overlay, invoked by holding the power button, and keep
everything on the phone. No cloud, no `INTERNET` permission.

> **Status:** early development. The repository contains the Gradle project and the
> database schema, not a usable app yet. The full pipeline is in [PLAN.md](PLAN.md).

## What is planned

- **Capture**: overlay with screenshot, crop, text and collection picker.
- **Journal**: entries, collections, notes and search, with all data on the device.
- **On-device AI**: a layer added later. Every capture feature works without it.

## Documents

| File | Contents |
|---|---|
| [`PLAN.md`](PLAN.md) | Development pipeline: phases, tests and completion criteria (in Italian) |
| [`SPECS.md`](SPECS.md) | Specification (v3.0): data schema, sync semantics, security. Desktop sections are frozen |
| [`AGENTS.md`](AGENTS.md) | Instructions for coding agents: commands, modules, invariants |
| `OLD_SPECS.md` | Previous specification (Tauri/Rust), kept for reference only |

## Stack

Kotlin, Jetpack Compose, Room, and Gradle with AGP 9 (built-in Kotlin). Tests use JUnit and
kotest; style and static analysis use ktlint and detekt.

## Layout

```
app/            Compose UI, overlay, services
core/model      protocol version, enums, domain types (pure Kotlin)
core/sync       vector clock, OR-Set, merge primitives (pure Kotlin)
core/data       Room: entities, DAOs, repositories
core/capture    screenshot and image pipeline
```

## Building

You need JDK 21 (the version is pinned in `mise.toml`) and an Android SDK with platform
37.2, which AGP downloads by itself if missing. If the SDK is not in `~/Android/Sdk`, create
a `local.properties` file with `sdk.dir=<path to the SDK>`.

```bash
./gradlew assembleDebug          # debug APK
./gradlew test                   # JVM and property tests
./gradlew ktlintCheck detekt     # style and static analysis
```

## Design invariants

- The manifest never declares the `INTERNET` permission.
- The database is encrypted with SQLCipher and the key never leaves the Android Keystore.
- Entries are never deleted: they only lose their collection membership.
- Vector clocks decide the order of changes, never the system clock.
