# CLAUDE.md

Guidance for working in this repository.

## What this is

**Rat-race-card** — a Kotlin Multiplatform (KMP) + Compose Multiplatform companion app for a "Cashflow / Rat Race" style board game. It tracks each player's finances (cash, deposit, loan, business, land, shares, funds, expenses) and supports two distinct game modes plus an online multiplayer backend.

Targets: **Android, iOS, Desktop (JVM), Web (Wasm/JS)**. App version is set in `composeApp/build.gradle.kts` (`version = "3.5"`).

## Modules

| Module | Purpose |
|--------|---------|
| `composeApp` | Thin app shell: `App()` entry, `SelectTypeScreen`, per-platform entry points (`MainActivity`/`main.kt`/`MainViewController`), Android app config, `BuildConfig`. Depends on `core` + `card` + `board`. |
| `core` | Common client layer: theme, reusable components, vector icons, **all Compose resources**, platform `expect`/`actual` (`Platform.kt`), `NanoRedux`, kRPC client factories (`coreModule`). Exposes its deps as `api`, so `card`/`board` inherit them. |
| `card` | Offline single-device card mode: `RatRace2CardStore`, `beans/`, `screen/second/**`, local KStore files (`cardModule`). |
| `board` | Online board game: `BoardViewModel`, `screen/board/**`, card decks, board list / load screens (`boardModule`). |
| `shared` | KMP library shared between client and server: data models (`Board`, `Player`, `Cards`, `Auction`, etc.) and the **kotlinx-rpc** service interfaces (`RaceRatService`, `RaceRatCardService`). |
| `server` | Ktor + Netty JVM backend hosting the kRPC services over WebSockets. Persists to MongoDB / Google Firestore + Cloud Storage. |
| `iosApp` | Xcode project wrapping the `ComposeApp` framework. |

`card` and `board` do not depend on each other — both go through `core`. Compose resources live only in `core` and are generated into the package `ua.vald_zx.game.rat.race.card.resources` (`publicResClass = true`), so every module imports `Res` from there.

The web build is **not** committed: `.github/workflows/deploy-pages.yml` builds the Wasm bundle on every push to `main` and deploys it straight to GitHub Pages (Pages source must be set to "GitHub Actions", not a branch). `proto/` is empty/scratch.

## Run mode switch (compile-time)

`App()` (`composeApp/.../card/App.kt`) picks the entry flow at compile time via `BuildConfig.CARD_ONLY_MODE`:

- **Full app** (default) → `FullApp()` — `SelectTypeScreen`, online board + player card.
- **Card-only prod build** → `CardOnlyApp()` — only the player-card flow (`PersonCard2Screen` / `RaceRate2Screen`).

The flag is a generated `BuildConfig` field (gmazzo buildconfig plugin) driven by the `cardOnly` Gradle property. To switch, pass `-PcardOnly=true` on any task or add `cardOnly=true` to `gradle.properties` / `local.properties` — no code edits. Config lives in the `buildConfig {}` block of `composeApp/build.gradle.kts`; it's generated into `commonMain` and wired into the Kotlin source set right after that block.

## Two game modes (important)

The app contains two largely separate gameplay systems. Don't conflate them:

1. **Offline / single-device card mode** — local state managed by a hand-rolled Redux store, `RatRace2CardStore` (`card/.../logic/RatRace2CardStore.kt`). State persisted locally via **KStore** JSON files (`Storages.kt`). Screens live under `screen/second/`. Optional lightweight P2P money-passing uses `RaceRatCardService`.
2. **Online board mode** — full multiplayer board game driven by the server. Client state in `BoardViewModel` (`board/.../logic/BoardViewModel.kt`), talking to the server via `RaceRatService`. Screens under `screen/board/`. Server is authoritative; the client observes `Event`/`GlobalEvent` flows.

## Code style

Write self-explanatory code instead of comments. Do **not** add explanatory comments — prefer clear names, small functions, and obvious structure so the code reads on its own. Only keep a comment when it carries information the code genuinely cannot (e.g. a required external link, a non-obvious workaround reason). Match the surrounding style of the file you edit.

## Architecture patterns

- **State management (offline):** custom minimal Redux in `logic/NanoRedux.kt` — `State` / `Action` / `Effect` interfaces and a `Store<S,A,E>` with `observeState()` / `observeSideEffect()` / `dispatch()`. `RatRace2CardStore.dispatch()` is one big `when(action)` reducer producing a new `RatRace2CardState`; one-shot UI events go through `sideEffect`.
- **State management (online):** `BoardViewModel` (AndroidX `ViewModel`) holds `BoardState`, dispatches `BoardUiAction`, and reacts to server `Event` streams.
- **Domain core (online):** pure, I/O-free game engine in `shared/` — `GameEngine.execute(snapshot, envelope)` → `GameExecution`, wrapped by `GameApplicationService` (board mutex, `GameRepository`, `GameCommandLog`). Behaviour is registered, not switched: `CellRuleRegistry` (`CellTypeId`), `EffectHandlerRegistry` (`EffectTypeId`), `FeatureRegistry` (`FeatureId` + version). `Board.revision` + `processedCommandIds` give optimistic concurrency and idempotency. **New online rules belong here, not in `RaceRatServiceImpl`.** See `docs/ARCHITECTURE.md`.
- **RPC:** `kotlinx-rpc` (kRPC) over Ktor WebSockets, JSON serialization. Service interfaces are annotated `@Rpc` in `shared/`. Client stubs are built in `core/.../di/Rpc.kt` (`getRaceRatService()` / `getRaceRatCardService()`); server impls are `RaceRatServiceImpl` / `RaceRatCardServiceImpl`.
- **DI:** Koin, one module per Gradle module — `coreModule` (`core/.../di/Rpc.kt`), `cardModule` (`card/.../di/CardModule.kt`), `boardModule` (`board/.../di/BoardModule.kt`). `App.kt` in `composeApp` wires all three into `KoinApplication`.
- **Navigation:** Voyager (`Navigator` / `CurrentScreen`, screens are `Screen` classes). Entry screen is `SelectTypeScreen`.
- **Localization:** Localina (`LocalinaApp`). UA/EN.
- **Theming:** `theme/` with `expect`/`actual` per platform; MaterialKolor for dynamic color. Dark mode via `LocalThemeIsDark`.
- **Platform code:** `expect`/`actual`. Common declarations in `core/.../Platform.kt` (`platformContext`, `openUrl`, `share`, `getTts`, `vibrateClick`, `noIme`) and `core/.../Storages.kt` (`getStore`), with `actual`s in `core`'s `androidMain` / `iosMain` / `jvmMain` / `wasmJsMain`. On Android the `Application`/`Activity` live in `composeApp` and register themselves into `core`'s `AndroidPlatform` holder.

## Where things live

All modules share the package root `ua.vald_zx.game.rat.race.card`.

`core/src/commonMain/.../card/`:
- `components/` — reusable Compose widgets.
- `theme/`, `Utils.kt`, `Storages.kt` (`getStore` expect), `Platform.kt`, `di/Rpc.kt` (`apiUrl`, service factories, `coreModule`).
- `logic/NanoRedux.kt` — the minimal Redux primitives.
- `screen/` — `InputScreen`, `SendScreen` (used by both modes).
- `resource/images/` — **vector icons authored as Kotlin `ImageVector` code** (large, low-signal; skip when exploring).
- `composeResources/` — strings (UA/EN), drawables, fonts, lottie/audio files. The only resource root in the project.

`card/src/commonMain/.../card/`:
- `logic/RatRace2CardStore.kt` — Redux store, reducer, `Statistics`.
- `screen/second/` — offline card-mode screens (+ `page/` tabs), `screen/ExportScreen.kt`.
- `beans/Models.kt` — offline-mode domain models (`Business`, `Land`, `Shares`, `Fund`, `Config`, `PlayerCard`).
- `Storages.kt` (`raceRate2KStore`, `statistics2KStore`), `di/CardModule.kt`.

`board/src/commonMain/.../card/`:
- `logic/BoardViewModel.kt`.
- `screen/board/` — online board-mode screens; `cards/` = card deck definitions & logic, `deck/` = card rendering, `page/` = asset tabs, `visualize/` = board drawing.
- `screen/BoardListScreen.kt`, `screen/LoadOnlineScreen.kt`, `components/preview/`, `di/BoardModule.kt`.

`shared/src/commonMain/.../shared/`:
- Domain core: `GameEngine.kt`, `GameApplicationService.kt`, `GameCommands.kt`, `GameCommandLog.kt`, `GameEnvironment.kt` (`GameRandom`/`GameClock`).
- Registries & content: `CellRules.kt`, `CardDefinitions.kt`, `CardEffects.kt`, `Features.kt`, `Cells.kt` (tracks, transitions, `CellTypeId`).
- Finance shared by both modes: `Finance.kt` (`FinancialAccount`, `FinancialSnapshot`, `MoneyService`, `PaymentPolicy`).
- Versioning: `BoardSnapshotMigrations.kt` (`schemaVersion`, `vN → vN+1` steps).
- Serialized models the server also uses: `Board.kt`, `Players.kt`, `Cards.kt`, `Auction.kt`, `Place.kt`, `ProfessionCard.kt`, `RaceRatService.kt`.

## Build & run

JDK 17+ required. Set Android SDK path in `local.properties`.

```bash
# Desktop (hot reload run configs "🔥Desktop 1/2" exist in .idea)
./gradlew :composeApp:run

# Android debug APK -> composeApp/build/outputs/apk/debug/RatRaceCard.apk
./gradlew :composeApp:assembleDebug

# Web (Wasm) dev server
./gradlew :composeApp:wasmJsBrowserDevelopmentRun --continue

# Production web bundle (what CI deploys) -> composeApp/build/dist/wasmJs/productionExecutable
./gradlew :composeApp:wasmJsBrowserDistribution -PcardOnly=true

# Server (Ktor)
./gradlew :server:run          # mainClass: io.ktor.server.netty.EngineMain, port 8080

# Server container (root Dockerfile; what Northflank builds). Needs no Android SDK.
docker build -t race-rat-server . && docker run -e PORT=8080 -p 8080:8080 race-rat-server

# iOS: open iosApp/iosApp.xcodeproj in Xcode, or run from Android Studio KMP plugin.
```

Tests:
```bash
./gradlew :composeApp:jvmTest                  # desktop UI tests
./gradlew :composeApp:iosSimulatorArm64Test    # iOS UI tests
./gradlew :composeApp:wasmJsBrowserTest        # web tests
./gradlew :composeApp:pixel5Check              # Android instrumented UI tests
./gradlew :server:test                         # server tests
```

CI runs `.github/workflows/ci.yml` (JVM + server tests, Android debug APK, WasmJS compile) on PRs and pushes to `main`, plus `.github/workflows/deploy-pages.yml` (Wasm bundle → GitHub Pages on push to `main`).

## Gotchas / conventions

- **`core/.../di/Rpc.kt` exposes `var apiUrl`** (defaulting to `PRODUCTION_API`). Debug builds automatically point to the local test server: Android debug uses `10.0.2.2:8080` on emulators or `LAN_API` on physical devices (with `usesCleartextTraffic=true` in `composeApp/src/debug/AndroidManifest.xml`), Desktop uses `ws://localhost:8080/api` (overridable via `API_URL` env), WasmJS uses `localhost:8080` when opened on localhost, and iOS uses `localhost:8080` for debug binaries. Override any platform at build time with `-PlocalApiUrl=ws://...` or `localApiUrl=...` in `local.properties`.
- Adding/changing a `@Rpc` method means editing **both** the interface in `shared/` and the impl in `server/`, and (for client) the call sites in the store/view model. Prefer a `GameCommand` through `executeCommand` over a new RPC method — the legacy per-scenario methods are being removed, not extended.
- The refactoring is mid-strangler: `BoardCard` sealed types coexist with `CardDefinition`, and `Board` carries three layout representations (`generatedPlaces`, `trackDefinitions`, `tracks`) resolved by `resolvedTracks()`. Don't add a fourth path — extend `tracks`.
- Cell/track code must key off `CellTypeId` and `TrackId`. `BoardLayer` is a legacy two-circle constant; use `legacyLayerOrNull()` only in null-safe spots, never a throwing mapping in a render path.
- New `Action`s go in the `RatRace2CardAction` sealed class **and** the `dispatch` `when` in `RatRace2CardStore.kt`. New one-shot UI events go in `RatRace2CardSideEffect`.
- Persisted local state is plain JSON via KStore; changing `@Serializable` model fields can break existing saved files — keep defaults on new fields.
- `resource/images/*.kt` are generated-style vector assets — large and noisy; the user has asked to ignore resource-heavy dirs during analysis.
- `server/src/main/resources/application.conf` binds `0.0.0.0` and honours `${?PORT}` / `${?HOST}` — required by any container host. The `main()` in `Application.kt` is unused by the packaged app (`mainClass` is `EngineMain`, which reads this file), so **anything that must run in production belongs in `Application.module()`**, not in `main()` — that is where `startBackgroundJobs()` (inactivity sweep + stuck-roll watchdog) is wired.
- Server event buses (`getGlobalEventBus`, `RaceRatServiceImpl.eventBus`, `checkStatusFlow`) must stay buffered with `BufferOverflow.DROP_OLDEST`. An unbuffered `MutableSharedFlow` deadlocks the whole board: `handleGlobalEvent` emits back into the bus it is collecting, so a rendezvous emit waits on itself forever. For the same reason, never `emit` while holding `boardMutex`/`playerMutex`.
- The server keeps all game state in-process (mutexes, `Storage` caches, event buses). It **must run as exactly one replica** — two instances do not share events and will overwrite each other's boards.
- Board generation (cards, professions, cell order) is server-side, seeded, and two-phase lazy — see `docs/GENERATION.md`. Phase 1 generates the economy anchor + professions and marks the board `playable = true`; Phase 2 generates inner-ring then outer-ring card texts in the background and streams them via `BoardChanged`.
- Server config/secrets: `.env` (see `.env.example` — `MONGODB_URI`, `MONGODB_DATABASE`, `ALLOWED_ORIGINS`, `LLM_API_KEY`/`LLM_API_URL`/`LLM_MODEL`, plus `LLM1_API_KEY`..`LLM9_API_KEY` for several accounts of the primary provider); Android release signing reads `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_STORE_FILE` from `local.properties` or environment variables. Treat all of these as secrets — don't echo or commit them.
- The Android `release` build uses minify + shrink (`proguard-rules.pro`).

## Tech stack

Kotlin 2.4.21 · Compose Multiplatform 1.12.2 · AGP 9.5.3 · Koin · Voyager · kotlinx-rpc 0.10.4 · Ktor 3.6.2 · kotlinx-coroutines/serialization/datetime · KStore · MongoDB driver + Google Cloud Firestore/Storage · Napier (logging) · Firebase Analytics/Crashlytics (Android) · MaterialKolor · Compottie (Lottie) · lexilabs sound/haptic · TTS. Versions are centralized in `gradle/libs.versions.toml` (use the `libs.*` accessors).
