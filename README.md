# Robin

Robin è un giornale visuale privacy-first per Android. L'idea: catturare il contesto di ciò
che si sta guardando tramite un overlay, richiamato tenendo premuto il tasto di accensione, e
tenere tutto sul telefono. Nessun cloud, nessun permesso `INTERNET`.

> **Stato:** sviluppo iniziale. Il repository contiene il progetto Gradle e lo schema del
> database, non un'app utilizzabile. La pipeline completa è in [PLAN.md](PLAN.md).

## Cosa è previsto

- **Cattura**: overlay con screenshot, ritaglio, testo e scelta della collezione.
- **Giornale**: entry, collezioni, note e ricerca, con tutti i dati sul dispositivo.
- **AI sul dispositivo**: un layer aggiunto in seguito. Ogni funzione di cattura funziona anche senza.

## Documenti

| File | Contenuto |
|---|---|
| [`PLAN.md`](PLAN.md) | Pipeline di sviluppo: fasi, test e criteri di completamento |
| [`SPECS.md`](SPECS.md) | Specifica (v3.0): schema dei dati, semantica di sync, sicurezza. Le sezioni sul desktop sono congelate |
| [`AGENTS.md`](AGENTS.md) | Istruzioni per gli agenti di coding: comandi, moduli, invarianti |
| `OLD_SPECS.md` | Vecchia specifica (Tauri/Rust), tenuta solo come riferimento |

## Stack

Kotlin, Jetpack Compose, Room e Gradle con AGP 9 (Kotlin integrato). I test usano JUnit e
kotest; stile e analisi statica con ktlint e detekt.

## Struttura

```
app/            UI Compose, overlay, servizi
core/model      versione di protocollo, enum, tipi di dominio (Kotlin puro)
core/sync       vector clock, OR-Set, primitive di merge (Kotlin puro)
core/data       Room: entità, DAO, repository
core/capture    pipeline di screenshot e immagini
```

## Build

Servono il JDK 21 (la versione è fissata in `mise.toml`) e un Android SDK con la piattaforma
37.2, che AGP scarica da solo se manca. Se l'SDK non è in `~/Android/Sdk`, crea un file
`local.properties` con `sdk.dir=<percorso dell'SDK>`.

```bash
./gradlew assembleDebug          # APK di debug
./gradlew test                   # test JVM e property test
./gradlew ktlintCheck detekt     # stile e analisi statica
```

## Invarianti di design

- Il manifest non dichiara mai il permesso `INTERNET`.
- Il database è cifrato con SQLCipher e la chiave resta nel Keystore di Android.
- Le entry non vengono mai cancellate: perdono solo l'appartenenza a una collezione.
- L'ordine delle modifiche lo decidono i vector clock, mai l'orologio di sistema.
