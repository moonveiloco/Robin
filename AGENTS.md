# AGENTS.md

## Repo state: design docs only, no code yet

This repository currently contains **specifications, not implementation**. There is no
`server/` or `app/` directory yet — the codebase is planned but not started. Do not
hunt for code; the source of truth is the markdown.

## File roles

- `SPECS.md` — **authoritative spec (v2.1)**. Read this first. Single source of truth for
  schema (§5), API (§4), desktop server (§6), phone client (§7), folder structure (§11:
  monorepo layout, §6.1: `server/robin/` package layout). Top of file has a revision
  history header — **update it whenever the spec's semantics change**.
- `PLAN.md` — implementation plan. Phases 0–11 with per-phase `Implement`/`Test` lists and
  a dependency graph (line 556). Phases are strictly ordered; Phase 3 (pure sync logic)
  is a prerequisite for both Phase 4 (server sync API) and Phase 8 (phone mirror).
- `OLD_SPECS.md` — **superseded, reference only.** It describes the abandoned Tauri/Rust
  desktop. The current desktop stack is **Python 3.12+ / FastAPI**, never Rust. Do not
  implement from OLD_SPECS.md.
- `Architecture.svg` — architecture diagram.

## Critical: working tree vs committed SPECS.md

`SPECS.md` in the working tree is the **uncommitted v2.1 rewrite** (Python/FastAPI,
revision-history header). The committed version (only commit: `c1b4525`) is the older
Tauri/Rust-era spec. Always read the file, never `git show HEAD:SPECS.md`.

## Planned stack & conventions (from PLAN.md "Guiding principles")

- Python 3.12+, `uv` for venv/deps. Dev deps: `pytest`, `pytest-asyncio`, `hypothesis`,
  `ruff`, `mypy`. Kotlin 2.x, Compose, Room, SQLCipher, `./gradlew`.
- Planned commands (once code lands):
  - `cd server && uv sync && uv run uvicorn robin.main:app`
  - `cd server && uv run pytest` · `uv run ruff check .` · `uv run mypy robin`
  - `cd app && ./gradlew assembleDebug`
  - CI (`.github/workflows/ci.yml`, planned): matrix Python 3.12 + JDK 21; jobs
    `server-lint`, `server-test`, `app-build`.
- `server/robin/protocol.py` is the **single source of truth** for `PROTOCOL_VERSION` /
  `SCHEMA_VERSION` (both `"2.0"`), mirrored by `app/.../protocol/Protocol.kt`. Keep in sync.

## Architecture invariants (what an implementation must not violate)

- **Local network only, no cloud.** Phone APK has **no `INTERNET` permission**.
- **Symmetric data**: phone (Room + SQLCipher) and desktop (SQLite via SQLAlchemy 2.0 +
  aiosqlite) hold identical copies of the same schema.
- **Conflict resolution is vector-clock based, never wall-clock.** Tie-break = `MAIN_DEVICE`
  authority. Collection membership uses a CRDT OR-Set (`entry_collection_xref`, append-only
  tombstones). Entries are never deleted — they lose collection membership instead (§10.7).
- **Sync/merge/nudge logic must be pure functions** (no I/O), property-tested with
  `hypothesis`; HTTP/DB layers are thin adapters. Server (Python) and phone (Kotlin)
  intentionally duplicate this logic; both carry mirror test suites.
- **Desktop SQLCipher is mandatory**; `--insecure-no-encryption` exists for headless CI only
  and must log a loud warning (§10.3).
- API auth: `X-Robin-Pairing-Token` on all `/api/v1/*` **except** `/ping`. Port 9876,
  `/ping` exempt, sync batching `max_entries=50` (default), screenshots JPEG q80 max 1280px,
  phone trigger = long-press power button overlay. Nudge, smart filing, TLS, backup,
  multi-device are explicitly post-MVP.