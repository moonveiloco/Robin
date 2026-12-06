# PLAN.md — Robin · Development pipeline (Android-first/only)

> Revision history:
> - **v3.0 (2026-12-03)** — riscrittura completa dopo il pivot **Android-first/only in Kotlin**.
>   MVP journal-first senza AI; trigger globale in MVP; core sync puro costruito ma con
>   trasporto congelato; STT/inference on-device post-MVP. Sostituisce il piano perduto
>   ("fasi 0–11", mai committato: esiste solo la descrizione nel vecchio AGENTS.md).
> - Fonte di verità delle *semantics*: `SPECS.md` v2.1, con le modifiche di scope di §0.

---

## D7 — Decisione differita (2026-12-06): provider di inferenza self-hosted in LAN

**Scenario:** un utente ha hardware proprio (server in LAN con GPU — llama.cpp, Ollama,
LM Studio e simili) e vuole usarlo per l'inferenza. Non è un cloud provider di terzi:
nessun dato lascia l'hardware dell'utente. **Non è** lo scongelamento del Gruppo C:
solo inferenza (una entry per richiesta), niente sync/pairing/trasporto del journal.

**Stato:** differita. Non fa parte dell'MVP (Gruppo A — R6, scope creep) e non blocca il
Gruppo B. Da ragionare in un **branch dedicato con un mini-ADR** quando il journal
funziona (post-Fase 8, insieme o prima del Gruppo B). Il terreno è già backend-agnostic
per costruzione: Fase 3 CAS sulla macchina a stati, Fase 10 engine a interfaccia — un
futuro `LocalNetworkEngine` è solo una seconda implementazione, schema intatto, fallback
a `SKIPPED` se il server è irraggiungibile.

**Il punto tecnico decisivo:** `android.permission.INTERNET` serve per *qualsiasi*
traffico di rete, anche verso un server a 2 metri in LAN. La scelta reale è come (se)
rilassare l'invariante no-INTERNET di §7.1:

| Opzione | Pro | Contro |
|---|---|---|
| APK unico con `INTERNET` + opt-in esplicito | semplicità, un solo binario | invariante cambiata per tutti |
| Flavor `network` separato (default senza permesso) | **invariante intatta di default**, chi vuole il server sideloada l'altro APK | due binari da mantenere |
| Esclusione (solo Gruppo B on-device) | zero ambiguità | lo scenario resta fuori |

**Agenda del mini-ADR (nel branch dedicato):**
1. Distribuzione: APK unico opt-in vs flavor `network` separato.
2. Sicurezza in LAN: HTTP in chiaro + token vs TLS self-signed importato vs mTLS
   (il §12.7 congelato torna utile qui).
3. Cleartext policy: `networkSecurityConfig` limitata all'host configurato dall'utente.
4. Contratto endpoint: OpenAI-compatible (llama.cpp/Ollama/LM Studio parlano già quella,
   zero codice server) vs riattivare il protocollo §4 (più controllo, più costo).
5. Audit: loggare solo il provider usato (on-device / local-server), mai il contenuto.

Promesse che restano in piedi qualunque sia l'esito: *no cloud di terzi, no telemetria*
e §1 — ogni funzione di cattura funziona offline (l'inferenza è opzionale a monte).

---

## 0. Decisioni di fondo (2026-12-03)

Queste decisioni ridefiniscono lo scope di SPECS.md v2.1. Quando si passa all'implementazione,
SPECS.md va aggiornato a v3.0 (header di revisione, come da sua convenzione) con la checklist a
fondo sezione.

| # | Decisione | Conseguenza sulla spec |
|---|---|---|
| D1 | **Android-first/only, tutto Kotlin.** Nessun componente Python. Il desktop esce dalla roadmap (congelato, Gruppo C). | §4 (API), §6 (server), §8 (nudge), §11 (`server/`, `web/`) → congelati |
| D2 | **MVP senza AI** — journal-first, coerente con la filosofia §1 (*"every capture feature works without a desktop"*). Inference on-device = Gruppo B, post-MVP. | §7.4/§7.5 restano validi come macchina a stati; `inference_state` parte da `SKIPPED`; il toggle "Analyze" dell'overlay esiste ma resta dormiente ("Save only") |
| D3 | **Trigger globale in MVP**: long-press power → Assistente (`VoiceInteractionService`), con fallback Accessibility/tile/share. È l'identità del prodotto: accettiamo i costi di permessi e UX di attivazione. | §7.1 overlay e §11 `assistant/` promossi a fase critica |
| D4 | **Sync: colonne sì, trasporto no.** Schema con colonne sync (§5.1) e core puro (VectorClock, OrSet, primitive di merge) costruiti e property-tested in MVP: sono invarianti anche single-device (OR-Set tombstone, `vc_bump`). Transport/pairing/wiring: Gruppo C. | §3, §5.3, §5.5, §4.2 → congelati |
| D5 | **STT Whisper post-MVP** (Gruppo B). Risolve in una fase dedicata la contraddizione INTERNET (§7.1 "model download" vs invariante *no INTERNET permission*). | Mic/voice escluso dall'overlay MVP |
| D6 | `Protocol.kt` diventa la **single source of truth** di `PROTOCOL_VERSION`/`SCHEMA_VERSION` (era `server/robin/protocol.py`). | §4 header + AGENTS.md |

**Checklist modifiche a SPECS.md (v3.0) da fare in implementazione:**
1. Header di revisione: v3.0 — scope Android-first/only (D1–D6).
2. §1/§2: visione senza dualismo phone+desktop; rigenerare `Architecture.svg`.
3. Marcare §3, §4, §5.3, §5.5, §6, §8 come `[FROZEN — vedi PLAN.md, Gruppo C]`.
4. §5.4: nota sull'incoerenza del merge collections via `last_modified` wall-clock (vs vector
   clock degli entry) — da risolvere solo se il Gruppo C si scongela.
5. §7.1: rimuovere l'eccezione "Whisper STT model download" (violerebbe il no-INTERNET);
   rinviare al Gruppo B con la decisione bundle/import-via-SAF.
6. §11: folder structure senza `server/`; layout moduli Gradle di §2 di questo piano.
7. AGENTS.md: stack senza `uv/pytest/ruff/mypy` (solo Gradle), puntare a questo piano,
   rimuovere i riferimenti al vecchio PLAN.md perduto.

---

## 1. Stack

| Strumento | Scelta | Note |
|---|---|---|
| Linguaggio | Kotlin 2.x | unico linguaggio del repo |
| UI | Jetpack Compose + Material 3; single-activity + Navigation Compose | |
| DB | Room 2.8+ | schema §5.0/§5.1; KMP-ready se il Gruppo C torna |
| Encryption | SQLCipher for Android (`net.zetetic:sqlcipher-android`) + `SupportOpenHelperFactory` | chiave da Android Keystore (StrongBox se disponibile); flag `robin.debug.insecure_no_encryption` SOLO per CI/emulator con warning forte (spec §10.3) |
| DI | Koin | leggero, KMP-friendly |
| Serializzazione | kotlinx.serialization | `version_vector` + DTO wire (Gruppo C) |
| Date | kotlinx-datetime | wall-clock solo display (§5.1) |
| Test | JUnit 5 + kotest (property), Robolectric, Compose UI test, Turbine | property test = gate permanente |
| Lint/format | ktlint + detekt | |
| Build | Gradle 9.9 (wrapper), AGP 9.5 (built-in Kotlin), JDK 21 pinato in `mise.toml` | compileSdk 37.2 · minSdk 30 · targetSdk 36 |
| CI | GitHub Actions: `build` / `unit` / `lint` (+ `instrumented` da Fase 3, API 30+ managed device) | workflow pronto in `.github/workflows/ci.yml`; senza remote il gate è locale |

---

## 2. Struttura moduli

```
robin/                            # repo root = progetto Gradle
├── settings.gradle.kts
├── app/                          # Compose UI, overlay, services, DI wiring
├── core/
│   ├── model/                    # PURE Kotlin: Protocol.kt, enum, tipi di dominio (VersionVector)
│   ├── sync/                     # PURE Kotlin: VectorClock, OrSet, primitive merge
│   ├── data/                     # entità Room, DAO, repository (vc_bump qui), SQLCipher
│   └── capture/                   # screenshot/immagini: compressione q80/1280px, storage
├── .github/workflows/ci.yml
└── (docs: SPECS.md, PLAN.md, Architecture.svg, ...)
```

Regole:
- `core/model` e `core/sync` sono moduli JVM **senza dipendenze Android** (test rapidi, riutilizzabili).
- Package root `com.contextos.app` (continuità con la spec, §7.1).
- Il **Repository è l'unico punto di scrittura** e applica `vc_bump` (§5.4) atomicamente
  nella stessa transazione — sin da subito, anche single-device.
- `entry_collection_xref`: mai `DELETE`, solo tombstone (§5.0.3, §10.7).

---

## 3. Gruppo A — MVP (Fasi 0–8, strettamente ordinate)

**Gate tra fasi (regola utente):** una fase è completata solo quando la sua lista **Test è
implementata e verde** (localmente o in CI). La fase successiva **non inizia** prima.

### Fase 0 — Igiene repo + scaffold + CI `[x]`
Implement:
- Committare lo stato attuale così com'è (SPECS.md v2.1, OLD_SPECS.md, AGENTS.md) — storia
  pulita prima del pivot.
- De-ignorare PLAN.md (rimuovere la riga da `.gitignore`) e committare questo piano; la
  convenzione "piani nel repo todo" per ROBIN è sospesa (e il registro `robin.plan` lì è
  stantio: correggerlo o rimuoverlo).
- Aggiornare AGENTS.md (D6 + stack Gradle, checklist §0).
- Scaffold Gradle: version catalog, moduli `:app` + `core/*`, AGP 8.x, JDK 21, Compose BOM.
- CI: workflow `build` / `unit` / `lint` su PR e push; ktlint + detekt con baseline.

Test:
- CI verde su commit "empty app" (MainActivity + Hello-Compose).
- `./gradlew tasks` / `assembleDebug` / `test` / `lint` puliti.

DoD: repo pulito, pipeline CI attiva.

> **Fatto** (commit `832c8bb`). Build locale verde: `assembleDebug`, `ktlintCheck` (anche
> script di root), `detekt`, `test`. Nessun remote git: il workflow CI è pronto ma inattivo,
> il gate è la verifica locale.

### Fase 1 — Protocollo & schema `[x]`
Implement:
- `core/model/Protocol.kt`: `PROTOCOL_VERSION="2.0"`, `SCHEMA_VERSION="2.0"` (single source, D6).
- Entità Room (in `core/data`) per le 9 tabelle (§5.0.x **+ colonne sync §5.1**; `version_vector` su
  entries/notes; PK composta `(entry_id, collection_id, assigned_by)` per l'xref).
- Enum: `InferenceState`, `SyncState`, `FiledBy`, `OriginDevice` + TypeConverter.
- Room `exportSchema = true` → JSON in repo per review.
- Nota: `SCHEMA_VERSION` è la versione *logica* di protocollo; la `version` di Room è il
  contatore migrazioni (parte da 1). Non confonderle.

Test:
- Round-trip serializzazione `version_vector`.
- Sanity check colonne/enum vs §5.0.

DoD: schema Room completo e revisionabile via export JSON.

> **Fatto** (commit feat/phase-1). `Protocol.kt` + 4 enum + `VersionVector` (pure JVM) in
> `core/model`; 9 entità Room in `core/data` con colonne sync §5.1 — 3 eccezioni documentate
> (xref usa `assigned_by`, audit_log `origin_device`, nudge_feedback `updated_by`) — PK
> composta sull'xref, FK spec-faithful, default §5.0 esportati; `schemas/…/1.json` committato.
> Room Gradle plugin (`room { schemaDirectory }`) con AGP 9.5: ok. Gate: 8 test schema-sanity
> su `1.json` + 5 test model (property round-trip) verdi; `assembleDebug`/`test`/`ktlintCheck`/
> `detekt` puliti. DAO e SQLCipher: Fase 3.

### Fase 2 — Core puro: semantica sync `[x]`
Implement (`core/sync`, ZERO dipendenze Android):
- `VectorClock.kt`: compare (dominanza/concorrenza), merge, bump (§5.4).
- `OrSet.kt`: membership attiva = almeno una riga non tombstoned; remove = tombstone;
  merge = union (§5.0.3).
- `Merge.kt`: primitive field-level con ownership map entries/notes + tie-break
  MAIN_DEVICE (§5.4). Non wired a I/O: fissano gli invarianti e restano pronte per Gruppo B/C.

Test (kotest property — **gate permanente su ogni PR**):
- OR-Set: commutatività, idempotenza, convergenza (add/remove ripetuti in ordini diversi).
- VectorClock: ordine parziale, concorrenza simmetrica, bump monotono.
- Merge: determinismo con tie-break; i campi owned non vengono toccati dal merge.

DoD: property suite verde; nessun import `android.*` nel modulo.

> **Fatto** (commit feat/phase-2). `core/sync` pure JVM: `VectorClock` (compare/merge/bump
> saturante), `OrSet` su `Membership` (attiva-iff, union con same-tag remove-wins e
> add-wins concorrenti, edge case §5.0.3 documentati), `Merge` field-level role-typed
> (`EntryFields`/`NoteFields` con ownership map §5.4 in KDoc, tie-break MAIN_DEVICE,
> flag `conflict` per l'audit). Gate: 13 property test kotest (ordine parziale, bump
> monotono, OR-Set commutativo/idempotente/convergente, owned intatti, determinismo);
> nessun import `android.*`; `assembleDebug`/`test`/`ktlintCheck`/`detekt` puliti.
> Non wired a I/O: pronti per Fase 3 e Gruppo B/C.

### Fase 3 — Data layer `[x]`
Implement:
- `core/data`: `ContextDatabase` (Room) + DAO per le 9 tabelle.
- SQLCipher: `SupportOpenHelperFactory` + passphrase da Keystore; escape hatch
  `robin.debug.insecure_no_encryption` per CI con warning forte (§10.3).
- Repository: Entry/Collection/Note/Settings + helper audit_log; **`vc_bump` atomic** su ogni
  write di entries/notes; tombstone-only per xref.
- Pattern **CAS** per `inference_state` (DAO: `UPDATE … WHERE inference_state=?`) — sarà
  usato dal Gruppo B, il pattern entra ora.
- Strategia migrazioni Room + test con `MigrationTestHelper`.

Test:
- Robolectric: repository (vc_bump chiamato, tombstone scritti, nessun hard-delete).
- Instrumented (API 30+): open SQLCipher, CRUD, migrazione.

DoD: dati persistenti cifrati; invarianti coperti da test.

> **Fatto** (commit feat/phase-3). 9 DAO su `ContextDatabase`; `DatabaseKeyProvider`
> (passphrase 32B random, wrappata AES/GCM da Keystore con StrongBox se presente — il
> gate biometrico/PIN di §10.3 è rimandato a Settings/onboarding, il core crypto è già
> swappabile); `DatabaseFactory` SQLCipher con escape hatch `robin.debug.insecure_no_encryption`
> (Settings.Global, solo debug, warning forte). Repository Entry/Note/Collection/Settings+Audit:
> `vc_bump` atomico in transazione SOLO su campi phone-owned/shared (§5.4), row `MODIFIED`,
> xref = upsert+tombstone (mai DELETE; il CASCADE della spec pulisce le righe quando la
> collezione viene eliminata, §10.7 — le entry restano "Uncategorized"), CAS su
> `inference_state` senza bump (desktop-owned, §5.5). `app_settings` → `SettingsKeys` §5.0.8.
> Migrazioni: schema export + `MigrationTestHelper` (Robolectric, scaffold v1). Test: 23 unit
> (Robolectric su JUnit4+vintage, in-memory) + 3 instrumented via **Gradle Managed Device
> `api30` ATD** (SQLCipher open/CRUD/reopen, passphrase sbagliata rifiutata, Keystore stabile);
> CI con nuovo job `instrumented`. `assembleDebug`/`test`/`ktlintCheck`/`detekt` puliti.

### Fase 4 — App shell & UI journal `[x]`
Implement:
- Single-activity Compose: navigazione Journal / Collections / Notes / Settings / Audit.
- `JournalScreen` (§7.1): lista newest-first, thumbnail, filtri All/Notes/Errors, → detail.
- `EntryDetail`: immagine zoomabile, testo utente, chips collezione (add/remove → tombstone),
  "Promote to Note"; sezione tool nascosta (no AI in MVP, D2).
- `CollectionsScreen` + detail + CRUD: delete collezione = tombstone membership; le entry
  restano e finiscono in "Uncategorized" (§10.7).
- `NotesScreen`; `SettingsScreen` (capture defaults, guest mode, storage; placeholder
  `[RESERVED]` per smart filing/nudge); `AuditLogScreen`.
- **Developer Logs** (voce in Settings, sezione "Sviluppatore"):
  - toggle "Registra log" (default OFF, `app_settings.developer_logs_enabled`);
  - `diagnostics/Logger.kt`: classi pure (ring buffer in memoria + file sink ruotato e
    limitato in dimensione, in storage privato), redazione centrale;
  - **privacy dei log**: mai contenuto delle entry (testo utente, transcript, dati delle
    screenshot), mai passphrase/chiavi SQLCipher — solo eventi, stati, errori;
  - viewer minimale (ultime N righe) + pulsante **Esporta**: file via SAF
    (`ACTION_CREATE_DOCUMENT`, nessun permesso aggiuntivo) oppure share intent con
    FileProvider;
  - disponibile da subito per i test su dispositivo delle Fasi 5–6 (overlay, Assistant,
    Accessibility).
- Koin wiring; Flow → UI state.

Test:
- Compose UI test dei flussi principali (con dati seed/debug).
- Robolectric per ViewModel.
- Logger: ring buffer, rotazione e limite di dimensione (unit JVM); redazione dei campi
  sensibili (unit); il file esportato non contiene contenuto delle entry (unit sul formatter);
  toggle OFF → nessuna riga scritta su file.

DoD: l'app è un giornale completo e usabile ancora prima della cattura (dati inseriti a mano).

> **Fatto** (commit feat/phase-4). Single-activity Compose + Navigation (Journal/Collections/
> Notes/Settings/Audit/DevLogs, bottom bar sulle 4 top-level); `JournalScreen` newest-first con
> filtri All/Notes/Errors e thumbnail (Coil 3), FAB "Nuova voce" (solo testo — il giornale è
> usabile prima della cattura); `EntryDetail`: screenshot zoomabile (pinch+pan), testo
> editabile, chips collezione (assign/tombstone), "Promuovi a nota", sezione AI nascosta (D2);
> `CollectionsScreen` + detail (rinomina, delete §10.7); `NotesScreen` (crea/modifica);
> `SettingsScreen` (guest mode, storage privato, Analyze dormiente, [RESERVED], sezione
> Sviluppatore); `AuditLogScreen`; **Developer Logs**: `diagnostics/` classi pure (Redactor con
> redazione centrale + troncamento, RingBuffer, RotatingFileSink max 64KB×3, Logger OFF di
> default), viewer ultime N righe, export via SAF (`CreateDocument`); toggle su
> `app_settings.developer_logs_enabled`. Koin 4 wiring (db/repos/viewmodules; test module
> in-memory). VM con SavedStateHandle per le rotte con argomento. Test: 18 app (Logger unit JVM
> + VM Robolectric + Compose UI test Robolectric con dati seed) — 59 test totali nel repo;
> `assembleDebug`/`test`/`ktlintCheck`/`detekt` verdi (detekt config: FunctionNaming
> ignoreAnnotated Composable; ktlint function-naming off — convenzione Compose governata da detekt).

### Fase 5 — Capture pipeline + overlay `[ ]`
Implement:
- Ingressi: **share-sheet** (`ACTION_SEND`/`SEND_MULTIPLE`, testo+immagini) e **quick-settings
  tile** → aprono l'overlay.
- Overlay `TYPE_APPLICATION_OVERLAY` (permesso SYSTEM_ALERT_WINDOW + onboarding dedicato).
- Screenshot del contesto: **spike comparativo inizio fase** —
  (a) `AccessibilityService.takeScreenshot` (API 30+) vs (b) MediaProjection con grant
  riutilizzabile (API recenti). Decisione scritta nel repo (mini-ADR in `docs/`).
- Overlay layout §7.1: preview, crop (uCrop via AndroidView), input testo, collection picker
  (+ creazione rapida), toggle "Analyze" presente ma default OFF / "Save only" (D2).
- Save behavior §7.1: full-res `<id>.jpg` in storage privata + variante compressa
  `<id>.web.jpg` (JPEG q80, ≤1280px long edge, bicubic), atomicamente con la riga `entries`.
- Guest mode (§7.1): zero scritture, purge del file temporaneo, indicatore in UI.
- Entry creata con `inference_state=SKIPPED`; `QUEUED` riservato al Gruppo B.
- Notifica "Saved ✓" (`POST_NOTIFICATIONS`, API 33+).
- Mic/voice: NON in MVP (D5).

Test:
- Pipeline immagini: dimensioni/qualità delle varianti (instrumented).
- Guest mode: nessuna riga scritta (Robolectric).
- Share-sheet: intent filter end-to-end (connected).

DoD: cattura → salva → ritrova nel journal, da share-sheet e tile.

### Fase 6 — Gesto globale (long-press power) `[ ]`
Implement:
- **SPIKE prima di tutto** sul dispositivo target: (a) `VoiceInteractionService` come
  Assistente predefinito + `ScreenshotApi` (API 34+) vs (b) `AccessibilityService`
  (API 30+). Decisione in mini-ADR.
- Stack assistant §11: `RobinVoiceInteractionService` / `Session` / `SessionService`.
- Onboarding "Imposta Robin come assistente" (`RoleManager` ROLE_ASSISTANT /
  `ACTION_VOICE_INPUT_SETTINGS`), verifica e stato visibile in Settings.
- Session → screenshot del contesto → apertura overlay (riusa Fase 5).
- Fallback sempre vivi: tile + share-sheet (Fase 5).
- Nota OEM: alcuni vendor rimappano long-press power sul menu spegnimento → fallback
  documentato nella checklist test.

Test:
- Instrumented: lifecycle session, acquisizione screenshot, apertura overlay.
- Manuale: checklist sul/dispositivi target.

DoD: long-press power apre l'overlay con lo screenshot del contesto sul dispositivo target.

### Fase 7 — Ricerca + hardening `[ ]`
Implement:
- Ricerca: Room FTS su `user_text` + notes (+ `ai_response` quando arriverà, Gruppo B).
- R8 full mode + regole (Room, SQLCipher, kotlinx-serialization, Koin).
- Baseline profile (ProfileInstaller).
- Audit permessi: manifest con **ZERO INTERNET** (invariante), SYSTEM_ALERT_WINDOW,
  dichiarazione accessibility, ruolo assistant, POST_NOTIFICATIONS. StrictMode + LeakCanary
  in debug.
- Performance: immagini lazy (Coil), paginazione journal.

Test:
- FTS: risultati e ranking base.
- Smoke: build release con R8 (overlay + cattura funzionanti).

DoD: build release stabile, ricerca funzionante.

### Fase 8 — Release `[ ]`
Implement:
- Firma (keystore locale / Play App Signing se distribuito), scheme versionName/versionCode.
- CHANGELOG minimale + tag.
- Distribuzione: sideload APK o Play internal testing (a scelta).

Test: smoke su dispositivo reale; upgrade 1→successiva (migrazione Room).

DoD: APK firmato installabile; CI produce l'artifact. **MVP DONE.**

---

## 4. Gruppo B — AI on-device (post-MVP)

### Fase 9 — STT on-device `[ ]`
- Decisione modello/runtime: whisper.cpp JNI vs Vosk vs alternative leggere (tabella:
  dimensioni, latenza, licenza, qualità IT).
- Distribuzione modello **senza rompere l'invariante no-INTERNET**: bundled in APK vs
  import manuale via SAF (USB/file manager). Decisione esplicita che chiude la
  contraddizione §7.1 (D5).
- `AudioRecorder` 16kHz mono WAV → transcript → `entries.stt_transcript`; tasto mic
  nell'overlay.
- Gate di fattibilità: dimensioni APK/latenza/batteria.

### Fase 10 — Inference locale + tool layer `[ ]`
- Strategia: **spike** (a) VLM locale (llama.cpp JNI / MediaPipe multimodal) vs (b) OCR
  offline (ML Kit, bundled) + LLM testuale (MediaPipe LLM Inference API). Su mid-range (b) è
  la via pragmatica.
- Prompt: costanti hardcoded in Kotlin (spec §6.5) + `InputSanitizer` (§7.1) per l'hardening
  anti prompt-injection.
- Macchina a stati locale (§7.4 adattato): QUEUED→PROCESSING→DONE/ERROR_PERMANENT via CAS
  DAO (già F3), `retry_count`, timeout.
- Tool layer §7.1: Parser → Validator → Executor (AlarmManager, CalendarContract, notes DB,
  launch_app, notifiche) + dialoghi di approvazione (`requires_approval` per §6.2.2).
- Il toggle "Analyze" diventa funzionante; journal mostra `ai_response`; "Analyze now" su
  SKIPPED/ERROR.
- Nudge: fuori scope finché non c'è un secondo device (opzionale: rielaborarlo come
  WorkManager locale).
- **Provider self-hosted in LAN (D7, differito)**: non in questa fase. L'engine resta
  backend-agnostic (interfaccia + `OnDeviceEngine`): un eventuale `LocalNetworkEngine` si
  aggancia dopo senza toccare lo schema, con fallback a `SKIPPED` se irraggiungibile.
  Decisione + mini-ADR in branch dedicato post-MVP — agenda in **D7**, in testa al piano.

---

## 5. Gruppo C — Congelato (solo se resuscitato)

Sync transport/pairing (§3, §4), wiring di `ConflictResolver` (§5.3–5.5), nudge system (§8),
smart filing, desktop tutto-Kotlin (KMP/Ktor o Compose Desktop **riusando `core/model` e
`core/sync`**), TLS/mTLS (§12.7), backup/export cifrato (§10.6), multi-device (§12.3).

Regola: **nessuna riga di codice del Gruppo C prima della fine del Gruppo A.** Il core puro
(F2) è già pronto e property-tested: scongelare costerà solo il transport.

---

## 6. Grafo dipendenze

```
F0 → F1 → F2 → F3 → F4 → F5 → F6 → F7 → F8 ►  [MVP DONE]
                  │         ▲
                  │         └─ F5 usa F3 (data) e F4 (shell/overlay host)
                  └─ F2 (core puro) richiesto da F3 e da Gruppo B/C

Gruppo B:  F9 → F10            (dopo MVP DONE; F10 usa CAS di F3 + schema di F1)
Gruppo C:  sbloccato da F2 + F8 · fuori dal percorso critico
```

---

## 7. Risk register

| Rischio | Fase | Mitigazione / fallback |
|---|---|---|
| R1 — long-press power non intercettabile su alcune OEM | F6 | spike sul device target PRIMA di implementare; fallback tile/share sempre vivi |
| R2 — qualità/latenza screenshot via Accessibility | F5/F6 | spike comparativo Accessibility vs MediaProjection (mini-ADR) |
| R3 — frizione SQLCipher + Room | F3 | spike a inizio fase; escape hatch CI con warning forte |
| R4 — modello STT vs invariante no-INTERNET | F9 | opzione import via SAF (zero permessi extra) |
| R5 — VLM on-device non sostenibile su mid-range | F10 | strategia (b): OCR + LLM testuale |
| R6 — scope creep solo-dev | tutti | DoD per fase; property test come gate PR permanente |

---

## 8. Come lavorare con questo piano

- Le fasi del Gruppo A sono **strettamente ordinate**: una fase non parte senza il DoD della
  precedente — e il DoD **include i test della fase implementati e verdi** (gate tra fasi).
- Una fase = un branch (`phase/N`) + PR con gate CI (`build`/`unit`/`lint`; property test
  obbligatori).
- Comandi: `./gradlew assembleDebug` · `./gradlew test` · `./gradlew lint` ·
  `./gradlew connectedDebugAndroidTest`.
- Le checkbox `[ ]` → `[x]` vengono aggiornate durante il lavoro: il piano è anche il tracker.
- Le decisioni di §0 cambiano solo con una nuova sezione datata in testa al file.
