# Aether Clash — Repository Guide (`agent.md`)

## 1. Project Overview

### Identity
- **App name:** Aether Clash (`app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `metadata.json`)
- **Application ID:** `com.aistudio.aetherclash.vqrkzm` (`app/build.gradle.kts`)
- **Kotlin/Android namespace:** `com.example` (`app/build.gradle.kts` — do not rename source packages when changing `applicationId`)
- **One-line description:** Native Android 3D 1v1 fighting game built with Jetpack Compose, a custom OpenGL ES 3.0 renderer, a fixed-timestep Kotlin combat engine, procedural audio, and Firebase AI Logic features (coaching, matchup scouting, and image generation/editing).
- **Long description:** Aether Clash is a single-player, landscape-locked Android fighting game featuring 10 procedural 3D fighters (each with 3 combo trials, 30 total), 13 procedural 3D arenas (3 with active physics/hazard mechanics), and 3 game modes: Arcade (4-match ladder), Versus (1v1 vs CPU), and Training (infinite timer, auto-regen, 7 dummy presets, input history, 3D hitbox viewer, and combo trials). All 3D fighter geometry, animations, stages, shaders, particles, SFX WAVs, and dynamic combat music are synthesized procedurally at runtime; 5 high-resolution JPEG assets are pre-bundled for key art, featured fighter portraits (`seraph` and `titan`), the featured stage (`ruined_sector`), and the adaptive launcher icon. Cloud AI features run through Firebase AI Logic authenticated by Firebase App Check (no user sign-in or `GEMINI_API_KEY` required): pre-match matchup scouting, post-match telemetry-grounded coaching with multi-turn follow-up chat, and an in-app AI Art Studio for generating, editing, saving, and sharing 1:1 portraits and 16:9 key art, arena concepts, and victory posters.

### Problem It Solves & Target Users
- **Problem:** Delivers a self-contained, responsive 3D fighting game on Android without external game engines, bundled 3D model packs, or recorded audio assets, paired with tactical training tools (frame data, frame advantage, hitboxes, input buffer, combo trials) and automated AI coaching/art customization.
- **Target users:** Mobile fighting-game players (casual and mechanically oriented) and desktop/emulator players using a hardware keyboard.

### Current Stage
- **MVP / advanced prototype.** Core combat, 3D rendering, audio, local persistence, AI coaching/scouting, AI Art Studio, PNG sharing, and 56 offline JVM/Robolectric unit tests are implemented (`versionCode = 1`, `versionName = "1.0"`). Release minification (`isMinifyEnabled = false`), localization (`strings.xml` holds only `app_name`), local 2-player input, cloud sync, and Compose UI instrumentation tests are not implemented. Note: `metadata.json` still lists `"8 unique fighters, 12 OpenGL ES arenas"` (stale; see Section 9).

### Repo Layout at a Glance
```text
.
├── .aistudio/                # AI Studio platform workspace metadata and session artifacts
├── .build-outputs/           # Platform build output directory
├── .env.example              # Environment template (documents that no GEMINI_API_KEY is needed)
├── .gitignore                # Root git ignore rules (excludes .env, debug.keystore, local.properties, build/)
├── agent.md                  # This repository guide for AI agents
├── app/                      # Single Android application module (:app)
│   ├── .gitignore            # Excludes app/build
│   ├── build.gradle.kts      # Module Gradle config, signing, SDK versions, dependencies
│   ├── google-services.json  # Provisioned Firebase project configuration (do not copy secrets)
│   ├── proguard-rules.pro    # Default commented ProGuard template (minification disabled)
│   └── src/
│       ├── main/             # 37 Kotlin files (21,438 lines), AndroidManifest.xml, and res/
│       └── test/             # 4 offline JVM/Robolectric test files (2,047 lines, 56 tests)
├── build.gradle.kts          # Root Gradle plugin declarations (apply false)
├── debug.keystore.base64     # Base64-encoded debug keystore for container builds (do not modify)
├── gradle/
│   ├── libs.versions.toml    # Gradle Version Catalog (active and commented-out template deps)
│   └── wrapper/              # Gradle 9.3.1 wrapper JAR and properties
├── gradle.properties         # JVM args (-Xmx4g), parallel/cache/configuration-cache flags, Kotlin style
├── gradlew                   # Gradle wrapper launch script (Linux/macOS)
├── metadata.json             # AI Studio platform display metadata (name, description, capabilities)
└── settings.gradle.kts       # Plugin repositories, Foojay toolchain plugin, rootProject.name, include(":app")
```

No `.git/` directory, `README.md`, or `app/src/androidTest/` directory exists in the workspace.

---

## 2. Tech Stack

### Core Platform & Build Tools
| Category | Tool / Technology | Version / Value | Source |
| :--- | :--- | :--- | :--- |
| Language | Kotlin | `2.4.21` (via AGP built-in Kotlin + Compose plugin) | `gradle/libs.versions.toml` |
| Android Gradle Plugin | `com.android.application` | `9.1.1` | `gradle/libs.versions.toml` |
| Gradle Wrapper | Gradle | `9.3.1` (`gradle-9.3.1-bin.zip`) | `gradle/wrapper/gradle-wrapper.properties` |
| Toolchain Resolver | `org.gradle.toolchains.foojay-resolver-convention` | `1.0.0` | `settings.gradle.kts` |
| Java Compatibility | `sourceCompatibility` / `targetCompatibility` | Java `11` | `app/build.gradle.kts` |
| Android SDK | `compileSdk` / `targetSdk` / `minSdk` | `36` (minor `1`) / `36` / `24` | `app/build.gradle.kts` |
| Graphics API | OpenGL ES (`android.opengl.GLES30`, `EGL14`, `EGLExt`) | `3.0` (`0x00030000`, `required="true"`) | `app/src/main/AndroidManifest.xml` |
| Package Manager | Gradle Version Catalog (`libs.versions.toml`) | — | `gradle/libs.versions.toml` |
| KSP Plugin | `com.google.devtools.ksp` | `2.3.14` (applied, no active `ksp` deps) | `app/build.gradle.kts` |
| Secrets Plugin | `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` | `2.0.1` (reads `.env` / `.env.example`) | `app/build.gradle.kts` |
| Google Services Plugin | `com.google.gms.google-services` | `4.5.0` (`missingGoogleServicesStrategy = WARN`) | `app/build.gradle.kts` |

### Active Libraries (`app/build.gradle.kts`)
| Scope | Library / Artifact | Version | Purpose |
| :--- | :--- | :--- | :--- |
| `implementation` | `androidx.compose:compose-bom` | `2024.09.00` | Aligns Compose artifacts below |
| `implementation` | `compose.ui`, `ui-graphics`, `ui-tooling-preview` | BOM | Declarative UI, `Canvas`, graphics layers |
| `implementation` | `compose.material3` | BOM | Material 3 theme and widgets |
| `implementation` | `compose.material-icons-core`, `material-icons-extended` | BOM | Vector icons (`Icons.Filled`, `Icons.AutoMirrored`) |
| `implementation` | `androidx.activity:activity-compose` | `1.10.1` | `ComponentActivity`, `setContent`, `enableEdgeToEdge`, `BackHandler` |
| `implementation` | `androidx.core:core-ktx` | `1.18.0` | `FileProvider`, `WindowCompat`, KTX helpers |
| `implementation` | `androidx.datastore:datastore-preferences` | `1.1.7` | Local key-value persistence (`aether_clash_prefs`) |
| `implementation` | `androidx.lifecycle:lifecycle-runtime-ktx` | `2.8.7` | Lifecycle primitives |
| `implementation` | `androidx.lifecycle:lifecycle-runtime-compose` | `2.8.7` | `collectAsStateWithLifecycle`, `LocalLifecycleOwner` |
| `implementation` | `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.8.7` | `viewModel()` factory in Compose |
| `implementation` | `org.jetbrains.kotlinx:kotlinx-coroutines-core` | `1.10.2` | Coroutines, `StateFlow`, `SharedFlow` |
| `implementation` | `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.2` | `Dispatchers.Main` |
| `implementation` | `com.google.firebase:firebase-bom` | `35.1.0` | Aligns Firebase artifacts below |
| `implementation` | `com.google.firebase:firebase-ai` | BOM | `Firebase.ai` Gemini text and image generation |
| `implementation` | `com.google.firebase:firebase-appcheck-recaptcha` | BOM | Release-build App Check attestation |
| `implementation` | `com.google.firebase:firebase-appcheck-debug` | BOM | Debug-build App Check attestation |
| `testImplementation` | `junit:junit` | `4.13.2` | JUnit 4 runner |
| `testImplementation` | `org.robolectric:robolectric` | `4.16.1` | Offline Android JVM unit tests |
| `testImplementation` | `androidx.test:core` | `1.6.1` | `ApplicationProvider` |
| `testImplementation` | `androidx.test.ext:junit` | `1.3.0` | `AndroidJUnit4` runner |
| `testImplementation` | `androidx.compose.ui:ui-test-junit4` | BOM | Declared (no Compose UI tests currently written) |
| `testImplementation` | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | `1.10.2` | Coroutine testing utilities |
| `androidTestImplementation` | `compose-bom`, `ui-test-junit4`, `espresso-core` (`3.7.0`), `androidx.test.ext:junit` (`1.3.0`), `androidx.test:runner` (`1.6.2`) | See left | Template-declared; no `androidTest/` directory exists |
| `debugImplementation` | `compose.ui-tooling`, `compose.ui-test-manifest` | BOM | Debug preview/tooling |

### Commented-Out (Inactive) Template Dependencies
Declared in `gradle/libs.versions.toml` and commented out in `app/build.gradle.kts` (not compiled into the APK): `accompanist-permissions` (`0.37.3`), `camera-{camera2,core,lifecycle,view}` (`1.5.0`), `navigation-compose` (`2.8.9`), `room-{runtime,ktx,compiler}` (`2.7.0`), `coil-compose` (`2.7.0`), `retrofit` / `converter-moshi` (`2.12.0`), `firebase-firestore`, `firebase-auth`, `credentials` / `credentials-play-services-auth` (`1.5.0`), `googleid` (`1.1.1`), `okhttp` / `logging-interceptor` (`4.10.0`), `moshi-kotlin` / `moshi-kotlin-codegen` (`1.15.2`), `play-services-location` (`21.3.0`).

### Subsystem Summary
- **Styling approach:** Jetpack Compose Material 3 dark-only theme (`AetherClashTheme`) with custom `ColorScheme` (`Color.kt`), `Typography` (`Type.kt`) backed by 2 locally bundled `.ttf` fonts (`orbitron.ttf`, `plus_jakarta_sans.ttf`), and default Material 3 shapes.
- **State management:** Three Jetpack `ViewModel` instances (`GameViewModel`, `FightCoachViewModel`, `ArtStudioViewModel`) exposing immutable `StateFlow` and `SharedFlow`, collected via `collectAsStateWithLifecycle()`.
- **Routing:** Manual enum state switch (`when (route)` on `ScreenRoute`) in `MainActivity.kt` with per-screen/per-modal `BackHandler` hooks (`navigation-compose` is commented out).
- **Data fetching / networking:** No custom REST/Retrofit/Ktor/WebSocket client. All network calls go through the Firebase AI Logic SDK (`Firebase.ai.generativeModel(...)`). Images are decoded natively with `BitmapFactory` (Coil is commented out).
- **Audio & haptics:** `android.media.SoundPool` (10 streams, 16 synthesized mono PCM16 22,050 Hz WAVs), `android.media.AudioTrack` (`MODE_STREAM` dynamic 4-bar synth soundtrack), `android.speech.tts.TextToSpeech` (US English announcer), and Compose `LocalHapticFeedback` (no `VIBRATE` permission required).
- **Testing, linting, formatting:** JUnit 4 + Robolectric offline unit tests (`unitTests.isIncludeAndroidResources = true`). Android Lint is available via Gradle defaults. `kotlin.code.style=official` is set in `gradle.properties`; no `ktlint`, `detekt`, `spotless`, or `.editorconfig` is configured.
- **Backend / database / third-party services:** Firebase AI Logic and Firebase App Check (configured via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`). No Firebase Auth, Firestore, Room, analytics, crash reporting, or ad SDKs.

---

## 3. Architecture

### High-Level Data Flow
```text
┌─────────────────────────────────────────────────────────────────────────┐
│ MainActivity (ComponentActivity, sensorLandscape, edge-to-edge)         │
│  ├─ onCreate() -> configureAppCheck(context, intent)                    │
│  └─ AetherClashRoot() [Compose root]                                    │
│      ├─ Hardware keyboard listener (.onPreviewKeyEvent)                 │
│      ├─ AndroidView -> CombatGLSurfaceView (extends TextureView)        │
│      │    └─ GlTextureThread ("AetherGLThread", EGL14/GLES30)           │
│      │         └─ AetherRenderer (6-pass HDR + shadow + bloom)          │
│      │              ├─ ShaderProgram (8 GLSL ES 300 programs)           │
│      │              ├─ MeshLibrary (procedural GPU meshes)              │
│      │              ├─ ArenaRenderer3D (13 stages, VFX, particles)      │
│      │              └─ FighterRenderer3D + FighterPoseSolver (10 rigs)  │
│      ├─ Screen switch: when (ScreenRoute)                               │
│      │    MAIN_MENU | CHARACTER_SELECT | STAGE_SELECT |                 │
│      │    COMBAT | POST_MATCH | SETTINGS                                │
│      └─ Overlays: ArtStudioModal, VsClashBannerOverlay,                 │
│                   LaunchSplashOverlay                                   │
└───────────────┬──────────────────────┬──────────────────────┬───────────┘
                │ inputs / actions     │ telemetry / chat     │ art requests
                ▼                      ▼                      ▼
     ┌────────────────────┐ ┌────────────────────┐ ┌────────────────────┐
     │ GameViewModel      │ │ FightCoachViewModel│ │ ArtStudioViewModel │
     │ (AndroidViewModel) │ │ (ViewModel)        │ │ (AndroidViewModel) │
     │ • 60Hz fixed loop  │ │ • Primary/fallback │ │ • Primary/fallback │
     │   (Dispatchers.    │ │   Gemini streaming │ │   image gen & edit │
     │    Default)        │ │ • Chat history     │ │ • Undo stack (2)   │
     │ • @Volatile inputs │ │ • Rematch baseline │ │ • Disk cache IO    │
     └──┬───────┬──────┬──┘ └─────────┬──────────┘ └─────┬─────────┬────┘
        │       │      │              │                  │         │
        ▼       ▼      ▼              ▼                  ▼         ▼
 CombatEngine Audio  PlayerPrefs   Firebase.ai       Firebase.ai filesDir/ai_art/
 (pure JVM)   Engine Repository    (text stream)     (IMAGE)     & ArtShareHelper
  ├─ InputBuf (WAV/  (DataStore                                  -> FileProvider
  ├─ AiBrain  Track/  Prefs)
  └─ TrialTrk TTS)
```

### Key Architectural Patterns
- **MVVM + Unidirectional Data Flow:** UI composables receive immutable state and emit events via callback lambdas wired in `AetherClashRoot` (`app/src/main/java/com/example/MainActivity.kt`).
- **Fixed-Timestep Simulation Loop:** `GameViewModel.startCombatLoop()` runs on `Dispatchers.Default` with `FIXED_STEP_NS = 16_666_667L` (60 Hz), clamped frame delta `MAX_FRAME_DELTA_NS = 50_000_000L`, and `MAX_CATCHUP_STEPS = 3`. Touch/keyboard threads write `@Volatile` input flags; the simulation loop drains them via `consumeInput()`.
- **Pure-JVM Combat Boundary:** `CombatEngine.kt` imports no `android.*` or `androidx.*` packages, communicating outward strictly through callbacks (`onSfx`, `onAnnounce`, `onSpark`, `onVfx`) and returning `CombatSnapshot`. This boundary is enforced by `CombatArchitectureBoundaryTest.kt`. (Note: `FighterCatalog.kt` and `StageCatalog.kt` in `model/` do import `androidx.compose.ui.graphics.Color`.)
- **Decoupled `TextureView` EGL Thread:** `CombatGLSurfaceView` subclasses `android.view.TextureView` (not `GLSurfaceView`) to avoid `SurfaceSyncGroup` synchronization stalls under Compose overlays. It delegates EGL lifecycle and rendering to `GlTextureThread` (`"AetherGLThread"`), sharing scene state via a `@Volatile` `RenderSceneMode` and lock-free `ConcurrentLinkedQueue` VFX/spark queues.
- **Render Pausing Under Opaque Overlays:** `MainActivity.kt` disables continuous GL rendering via `glView.setRenderActive(false)` when `ArtStudioModal`, `LaunchSplashOverlay`, `POST_MATCH`, `SETTINGS`, or the `MAIN_MENU` cinematic backdrop (without `pendingVsClash`) is active.
- **Manual Constructor Injection / No DI Framework:** ViewModels instantiate their dependencies directly (`CombatAudioEngine`, `PlayerPrefsRepository`, `CombatEngine`, `Firebase.ai`) and are created via Compose `viewModel()`.
- **Strict Transient-Only AI Fallback:** Both `FightCoachViewModel` and `ArtStudioViewModel` fall back to a secondary Gemini model only on timeouts (`TimeoutCancellationException` / `RequestTimeoutException`), `QuotaExceededException`, or `ServerException` matching HTTP `429`/`503`/`504` or overload phrases—never on App Check failures or `400`/`401`/`403` (and `404` in `ArtStudioViewModel`). Pre-bundled art in `BundledArtCatalog` is never substituted as a fallback for failed generation requests.

### Layer Responsibilities
- **Entry points:**
  - App manifest & launcher activity: `app/src/main/AndroidManifest.xml` -> `com.example.MainActivity`
  - App Check bootstrap: `configureAppCheck(this, intent)` in `MainActivity.onCreate()` (runs before `setContent`)
  - Root composable & router: `AetherClashRoot()` in `app/src/main/java/com/example/MainActivity.kt` (line 123)
  - File sharing provider: `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`) configured via `app/src/main/res/xml/file_paths.xml`
- **Business logic / simulation:** `app/src/main/java/com/example/engine/` (`CombatEngine.kt`, `CombatInputBuffer.kt`, `CombatAiBrain.kt`), plus deterministic post-match grading helpers (`computeMatchAccuracyPercent`, `computeMatchGrade`) in `PostMatchScreen.kt` and prompt/filename/hex helpers in `ArtStudioViewModel.kt`.
- **State orchestration:** `app/src/main/java/com/example/viewmodel/GameViewModel.kt`, `app/src/main/java/com/example/ai/FightCoachViewModel.kt`, `app/src/main/java/com/example/ai/ArtStudioViewModel.kt`.
- **Data / persistence / OS integration:** `app/src/main/java/com/example/data/PlayerPrefsRepository.kt`, `app/src/main/java/com/example/ai/ArtShareHelper.kt`, `app/src/main/java/com/example/ai/BundledArtCatalog.kt`, `app/src/main/java/com/example/ai/AppCheckConfig.kt`, `app/src/main/java/com/example/audio/CombatAudioEngine.kt`.
- **Domain models & static catalogs:** `app/src/main/java/com/example/model/` (`CombatModels.kt`, `FighterCatalog.kt`, `StageCatalog.kt`).
- **3D rendering:** `app/src/main/java/com/example/gl/` (7 files).
- **UI & theme:** `app/src/main/java/com/example/ui/` (`screens/`, `components/`, `theme/`).

---

## 4. Features (Current)

| # | Feature | Primary Files | Status |
| :--- | :--- | :--- | :--- |
| 4.1 | Core 1v1 Combat Engine | `engine/CombatEngine.kt`, `model/CombatModels.kt` | ✅ Working |
| 4.2 | Input Buffer & Training Input History | `engine/CombatInputBuffer.kt` | ✅ Working |
| 4.3 | Defense, Evasion, Parry & Meter Breakers | `engine/CombatEngine.kt`, `model/CombatModels.kt` | ✅ Working |
| 4.4 | 10-Fighter Roster & Unique Specials | `model/FighterCatalog.kt`, `gl/FighterRenderer3D.kt` | ✅ Working |
| 4.5 | 13-Stage Catalog & Environment Hazards | `model/StageCatalog.kt`, `gl/ArenaRenderer3D.kt` | ✅ Working |
| 4.6 | CPU AI & Training Dummy Presets | `engine/CombatAiBrain.kt` | ✅ Working |
| 4.7 | Game Modes (Arcade, Versus, Training) | `viewmodel/GameViewModel.kt`, `ui/screens/` | ⚠️ Partial |
| 4.8 | Combo Trials & Frame Data Sheet | `model/CombatModels.kt`, `ui/components/TrainingHudPanels.kt` | ✅ Working |
| 4.9 | 6-Pass OpenGL ES 3.0 Renderer & Visual Styles | `gl/CombatGLSurfaceView.kt`, `gl/ShaderProgram.kt`, `gl/GlTextureThread.kt` | ✅ Working |
| 4.10 | Cinematic Overlays, Key Art & Launcher Icon | `ui/components/CinematicOverlays.kt`, `ai/BundledArtCatalog.kt` | ✅ Working |
| 4.11 | Procedural Audio, Dynamic Music & TTS Announcer | `audio/CombatAudioEngine.kt` | ✅ Working |
| 4.12 | Touch Controls, Haptics & Keyboard Controls | `ui/components/CombatControlsCluster.kt`, `MainActivity.kt` | ✅ Working |
| 4.13 | Pre-Match AI Scouting Briefing | `ai/FightCoachViewModel.kt`, `ui/screens/CharacterSelectScreen.kt` | ✅ Working |
| 4.14 | Post-Match Grading & AI Fight Coach | `ai/FightCoachViewModel.kt`, `ui/screens/PostMatchScreen.kt` | ✅ Working |
| 4.15 | AI Art Studio (Nano Banana 3) | `ai/ArtStudioViewModel.kt`, `ui/components/ArtStudioModal.kt` | ✅ Working |
| 4.16 | Zero-Permission Artwork Sharing | `ai/ArtShareHelper.kt`, `res/xml/file_paths.xml` | ✅ Working |
| 4.17 | Controls Guide, Settings & Local Persistence | `ui/components/ControlsGuideModal.kt`, `ui/screens/SettingsScreen.kt`, `data/PlayerPrefsRepository.kt` | ✅ Working |

### 4.1 Core 1v1 Combat Engine
- **Summary:** Fixed 60 Hz deterministic-step 3D-lane fighting simulation (best-of-3 rounds, 99-second timer, `arenaHalfWidth = 6.6f`, `arenaHalfDepth = 1.85f`).
- **User-facing behavior:** Walk, run, jump, crouch, 3-hit light chain (`LIGHT_1` -> `LIGHT_2` -> `LIGHT_3`), `LOW_SWEEP` (Down+Light), `HEAVY`, `ANTI_AIR_LAUNCHER` (Up+Special), aerial attacks (`AIR_LIGHT`, `AIR_HEAVY`, once-per-jump `AIR_SPECIAL`), `SPECIAL`, `EX_SPECIAL`, `GRAB` (guard-breaking side swap; simultaneous grabs trigger throw tech), and `ULTIMATE`. Supports hitstop, KO slow-motion, counter-hits, wall bounces, projectile clashes (equal-tier beams cancel; EX pierces standard shots), special/EX cancels on hit/block, jump-cancel on `LIGHT_2` and `ANTI_AIR_LAUNCHER`, and "PERFECT" round announcements.
- **Files / components involved:** `app/src/main/java/com/example/engine/CombatEngine.kt`, `app/src/main/java/com/example/model/CombatModels.kt`, `app/src/main/java/com/example/viewmodel/GameViewModel.kt`.
- **Data / APIs it depends on:** `FighterSpec`, `StageSpec`, `PlayerInputState`, `ActionType`, `CombatFrameDataCatalog`, `CombatSnapshot`, `MatchTelemetry`.
- **Edge cases and current limitations:** Single `CombatEngine` instance per `GameViewModel`; only P1 accepts external `PlayerInputState` (P2 is always driven by `CombatAiBrain`). `CombatEngine.kt` is 2,047 lines in one file.
- **Status:** ✅ Working

### 4.2 Input Buffer & Training Input History
- **Summary:** 6-frame priority input buffer for P1 plus a 10-entry Training-mode input history tape.
- **User-facing behavior:** Pressing an attack, dodge, sidestep, jump, grab, burst, or ultimate up to 6 frames before recovery ends executes it on the first free/cancelable frame. Simultaneous `heavyPressed && specialPressed` resolves to `EX_SPECIAL`. In Training mode, the 6 most recent inputs (with frame delta `+Nf`) render on screen from a 10-entry deque.
- **Files / components involved:** `app/src/main/java/com/example/engine/CombatInputBuffer.kt`, `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt` (`TrainingInputHistoryTape`).
- **Data / APIs it depends on:** `PlayerInputState`, `BufferedKind`, `BufferedCommand`, `InputHistoryEntry`.
- **Edge cases and current limitations:** Single-slot pending buffer (a later priority input overwrites an earlier buffered input within the 6-frame window). Direction-only holds suppress duplicates for `< 14` frames.
- **Status:** ✅ Working

### 4.3 Defense, Evasion, Parry & Meter Breakers
- **Summary:** High/low blocking, guard gauge, 7-frame perfect parry, dodge roll, 3D Z-lane sidestep, wake-up roll, EX Special, and Aether Burst.
- **User-facing behavior:** Hold Block to defend (Crouch+Block blocks `LOW_SWEEP`); blocking drains `guardMeter` and `0%` causes `GUARD_BREAK` (72f active, 1.25x damage taken). Blocking within `<= 7` frames triggers Perfect Parry (reflects chip damage and projectiles, restores `+18` guard). Dodge grants 12 invulnerable frames; 3D Sidestep shifts along the Z-axis with 10 invulnerable frames; holding Left/Right during late `KNOCKDOWN` executes `WAKEUP_ROLL`. `EX_SPECIAL` spends 35% ultimate meter (6f startup, 1.28x damage). `AETHER_BURST` (`B` or `Block+Special`/`EX`) spends 50% meter during hitstun/blockstun to push back the opponent.
- **Files / components involved:** `app/src/main/java/com/example/engine/CombatEngine.kt`, `app/src/main/java/com/example/model/CombatModels.kt`.
- **Data / APIs it depends on:** `FighterState` (`guardMeter`, `ultimateMeter`, `invulnerableFrames`, `blockStartFrame`), `CombatFrameDataCatalog` constants.
- **Edge cases and current limitations:** Projectiles carry `reflectedOnce` to avoid infinite reflect loops (`ProjectileState.reflectedOnce`).
- **Status:** ✅ Working

### 4.4 10-Fighter Roster & Unique Specials
- **Summary:** Ten distinct fighter archetypes with custom silhouettes, proportions, PBR parameters, palettes, stats, specials, and ultimates.
- **User-facing behavior:** Select from Kaelen (`kaelen`, Karate), Mira (`mira`, Muay Thai), Drax (`drax`, Wrestling), Sable (`sable`, Ninjutsu), Rook (`rook`, Boxing), Lyn (`lyn`, Taekwondo), Gor (`gor`, MMA), Nyx (`nyx`, Cyber-Brawler), Seraph (`seraph`, Blade Android — featured P1), and Titan (`titan`, War Machine — featured P2). Includes 10 `FighterSilhouette` variants and 10 `SpecialStyle` behaviors (projectiles, beams, teleport ambush, AoE slam, command grab, multi-hit rushes, 2-hit aerial-capable blade lunge, and hydraulic overdrive).
- **Files / components involved:** `app/src/main/java/com/example/model/FighterCatalog.kt`, `app/src/main/java/com/example/gl/FighterRenderer3D.kt`, `app/src/main/java/com/example/gl/FighterPoseSolver.kt`, `app/src/main/java/com/example/ui/screens/CharacterSelectScreen.kt`.
- **Data / APIs it depends on:** `FighterSpec`, `FighterCatalog.fighters`, `FighterCatalog.byId(id)` (defaults to `fighters.first()` on unknown ID).
- **Edge cases and current limitations:** Only `seraph` and `titan` ship with pre-bundled raster portrait drawables; the other 8 use procedural `Canvas` `FighterPortraitEmblem` unless the user generates custom portraits in AI Art Studio.
- **Status:** ✅ Working

### 4.5 13-Stage Catalog & Environment Hazards
- **Summary:** Thirteen themed 3D stages with distinct skies, lighting, floor reflectivity/roughness, ambient particles, and optional physics/hazards.
- **User-facing behavior:** Pick any of 13 stages on `StageSelectScreen` (or tap Random): `neon_rooftop` (0), `fight_club` (1), `ancient_temple` (2), `cyber_street` (3), `desert_ruins` (4), `arctic_base` (5), `volcanic_forge` (6 — `EDGE_HEAT`, 18 DMG/s), `sky_dojo` (7), `industrial_factory` (8), `jungle_shrine` (9), `space_station` (10 — `LOW_GRAVITY`, `-0.019`), `final_throne` (11 — `LOW_GRAVITY`, `-0.021`), and `ruined_sector` (12 — featured stage, displayed full-width at top). Hazards can be toggled globally in Settings (`stageHazardsEnabled`).
- **Files / components involved:** `app/src/main/java/com/example/model/StageCatalog.kt`, `app/src/main/java/com/example/gl/ArenaRenderer3D.kt`, `app/src/main/java/com/example/ui/screens/StageSelectScreen.kt`.
- **Data / APIs it depends on:** `StageSpec`, `StageMechanic`, `StageThemeType`, `AmbientParticleType`, `EnvironmentHazardType`.
- **Edge cases and current limitations:** Only `ruined_sector` ships with a pre-bundled backdrop image (`img_stage_ruins_1797428220663.jpg`); the other 12 render gradient cards unless customized in AI Art Studio. 10 of 13 stages use `EnvironmentHazardType.NONE`.
- **Status:** ✅ Working

### 4.6 CPU AI & Training Dummy Presets
- **Summary:** Rule-based reactive CPU opponent scaled by 3 difficulties plus 7 deterministic Training dummy modes.
- **User-facing behavior:** CPU scales reaction cooldown (18f Easy, 10f Normal, 5f Hard) and reaction/block/punish probabilities. On Normal/Hard it sidesteps projectiles, performs directional wake-up rolls, and uses EX specials; on Hard it fires Aether Burst to escape 3+ hit combos. In Training mode, users switch the dummy between `STAND`, `AUTO_BLOCK` ("Stand Guard"), `CROUCH_BLOCK` ("Crouch Guard"), `RANDOM_BLOCK` ("Random Guard"), `JUMP`, `WAKEUP_SWEEP`, and `COUNTER_ATTACK`.
- **Files / components involved:** `app/src/main/java/com/example/engine/CombatAiBrain.kt`, `app/src/main/java/com/example/model/CombatModels.kt`.
- **Data / APIs it depends on:** `Difficulty`, `TrainingDummyPreset`, `FighterState`, `ProjectileState`, injectable `kotlin.random.Random`.
- **Edge cases and current limitations:** `CombatAiBrain` caches its entire `PlayerInputState` (including one-shot button booleans) across `decisionCooldown` frames, and does not adapt specifically per fighter `SpecialStyle`.
- **Status:** ✅ Working

### 4.7 Game Modes (Arcade, Versus, Training)
- **Summary:** Three playable modes plus a Featured Clash quick-launch button (`seraph` vs `titan` on `ruined_sector` in Versus).
- **User-facing behavior:**
  - **Arcade:** 4-match championship ladder across `ARCADE_STAGE_INDICES = listOf(0, 3, 6, 11)` (`neon_rooftop`, `cyber_street`, `volcanic_forge`, `final_throne`). Tracks persistent `stageIndex`, `winStreak`, `score` (`1000 + newStreak * 250 + timeBonus`), `bestScore`, `championCleared`, and `fighterId`, allowing mid-run resume from `MainMenuScreen`.
  - **Versus:** Single-player 1v1 against CPU with P1/CPU picker, Swap, Random, Difficulty selector, and Stage Select.
  - **Training:** Infinite timer, auto-regen, lethal-health clamping (match never ends), dummy presets, hitbox toggle, live frame-advantage/damage/combo-damage readout, input history tape, combo trials, quick-reset button (`Tab` on keyboard), and inline Frame Data button.
- **Files / components involved:** `app/src/main/java/com/example/viewmodel/GameViewModel.kt`, `app/src/main/java/com/example/ui/screens/MainMenuScreen.kt`, `CharacterSelectScreen.kt`, `StageSelectScreen.kt`, `CombatHudOverlay.kt`.
- **Data / APIs it depends on:** `GameMode`, `ArcadeProgress`, `PlayerPrefsRepository`.
- **Edge cases and current limitations:** Marked ⚠️ Partial because: (1) `VERSUS` supports CPU opponents only (no local 2P or online multiplayer); (2) `ARCADE_STAGE_INDICES` omits `ruined_sector` (index 12); (3) `previewArcadeMatchup` always selects the first 3 non-P1/non-Drax fighters (`opponents[0..2]`) and finishes against `drax` (or `nyx` if P1 is `drax`), so `seraph` and `titan` never appear as Arcade opponents and ladder order never varies.
- **Status:** ⚠️ Partial

### 4.8 Combo Trials & Frame Data Sheet
- **Summary:** 30 character-specific combo trials (3 per fighter) with persistent mastery and a 17-entry 60 fps frame data drawer.
- **User-facing behavior:** In Training, `TrainingComboTrialCard` highlights completed and next required hits, displays `CLEARED!` / `MASTERED` badges, and cycles through the fighter's 3 trials. Mastery persists in DataStore and displays on `MainMenuScreen` (`X/30 TRIALS`) and `CharacterSelectScreen`. `FrameDataSideSheet` slides in from the right on Character Select, Training HUD, or Combat pause menu, displaying scaled startup/active/recovery bars, frame numbers, damage, stamina cost, and cancel notes.
- **Files / components involved:** `app/src/main/java/com/example/model/CombatModels.kt` (`CombatFrameDataCatalog`, `ComboTrialsCatalog`, `FrameDataEntry`, `ComboTrialSpec`, `ComboTrialState`), `app/src/main/java/com/example/engine/CombatInputBuffer.kt` (`ComboTrialTracker`), `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt`.
- **Data / APIs it depends on:** `clearedComboTrials` (`Set<String>` in `PlayerPrefsRepository`).
- **Edge cases and current limitations:** `ComboTrialsCatalog.trialsFor` maps 9 fighters explicitly and serves `nyx` via the `else` branch. Frame advantage on block/hit is shown live during Training (`lastFrameAdvantage`) rather than as static columns inside `FrameDataSideSheet`.
- **Status:** ✅ Working

### 4.9 6-Pass OpenGL ES 3.0 Renderer & Visual Styles
- **Summary:** Custom procedural 3D rendering pipeline with staged warm-up, HDR/LDR fallback, 3 shader styles, 3 quality tiers, and 3D-to-2D projected floating text.
- **User-facing behavior:** Renders `MenuShowcase` (slow camera orbit), `CharacterTurntable` (spinning fighter with interactive `SPECIAL`/`HEAVY`/`ULTIMATE` move preview), and `LiveCombat` (dynamic framing, shake, camera cues, reflections, afterimage trails, shockwaves, dust puffs, floor cracks, hit sparks, and Training hitboxes). Supports `VisualStyle` (`PBR_REALISTIC`, `CEL_ANIME` with inverted-hull outlines, `NEON_ARCADE`) and `GraphicsQuality` (`HIGH` 1.0x / 1024px shadow, `BALANCED` 0.85x / 768px, `PERFORMANCE` 0.70x / 512px).
- **Pipeline passes (`CombatGLSurfaceView.kt`):**
  1. `PASS 0`: Directional shadow map depth pass (`ShadowDepthShader`, front-face culled).
  2. `PASS 1`: Main 3D scene to linear HDR `sceneFbo` (`GL_RGBA16F` with automatic fallback to `GL_RGBA8` at `hdrEncodeScale = 0.5f`). Includes planar reflections when `floorReflectivity > 0.45f`, ground contact shadows, optional cel outlines, and ambient/spark particles.
  3. `PASS 2`: Emissive bloom extraction/target.
  4. `PASS 3`: 2-pass Gaussian blur (`BloomBlurShader`).
  5. `PASS 4`: Composite, post-FX pulse, and ACES tone mapping (`BloomCompositeShader`).
  6. `PASS 5`: Training mode 3D wireframe hitboxes/hurtboxes (`DebugBoxShader`, `WireBoxMesh`).
- **Files / components involved:** `app/src/main/java/com/example/gl/CombatGLSurfaceView.kt`, `GlTextureThread.kt`, `ShaderProgram.kt`, `MeshPrimitives.kt`, `ArenaRenderer3D.kt`, `FighterRenderer3D.kt`, `FighterPoseSolver.kt`.
- **Data / APIs it depends on:** `GLES30`, `EGL14`, `EGLExt`, `SurfaceTexture`, `RenderSceneMode`, `GraphicsQuality`, `VisualStyle`, `ProjectedFloatingText`.
- **Edge cases and current limitations:** Software renderers detected via `GL_RENDERER` are clamped to `SOFTWARE_RENDERER_MAX_DIM = 960` and `SOFTWARE_RENDERER_MAX_SHADOW = 512`. Devices lacking OpenGL ES 3.0 are blocked at install time (`android:required="true"`).
- **Status:** ✅ Working

### 4.10 Cinematic Overlays, Key Art & Launcher Icon
- **Summary:** Pre-bundled high-resolution artwork wired across the adaptive launcher icon, launch splash, main menu backdrop toggle, VS clash banner, and fighter/stage cards.
- **User-facing behavior:**
  - `LaunchSplashOverlay`: 1,150 ms animated zoom splash displaying custom key art (if saved) or `img_clash_hero_1797428214737.jpg`; tap or Back skips immediately.
  - `MainMenuScreen`: Displays animated `BreathingKeyArtBackdrop` by default (`menuCinematicBackdrop = true`) with a toggle to switch to the live 3D GL showcase (`MenuShowcase`).
  - `VsClashBannerOverlay`: 1,100 ms pre-match banner (spring-animated fighter panels + loading bar) shown before matches while GL remains active behind it to warm shaders; tap or Back skips.
  - `FighterPortraitVisual`: Resolves portrait priority as custom saved AI bitmap -> bundled drawable (`seraph`/`titan`) -> procedural `FighterPortraitEmblem`.
  - Adaptive launcher icon: `ic_launcher.xml` / `ic_launcher_round.xml` combine solid `#07090F` background with centered `66dp` `img_launcher_clash_1797428220149.jpg`.
- **Files / components involved:** `app/src/main/java/com/example/ui/components/CinematicOverlays.kt`, `app/src/main/java/com/example/ai/BundledArtCatalog.kt`, `app/src/main/res/drawable/img_*`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`.
- **Data / APIs it depends on:** `BundledArtCatalog`, `ArtStudioViewModel.customKeyArt` / `fighterPortraits` / `stageArt`.
- **Edge cases and current limitations:** Bundled artwork JPEGs are only provided for `seraph`, `titan`, `ruined_sector`, hero key art, and launcher icon.
- **Status:** ✅ Working

### 4.11 Procedural Audio, Dynamic Music & TTS Announcer
- **Summary:** Zero-asset synthesized SFX bank, adaptive 120 BPM 4-bar combat music loop, and Android TTS voice announcer.
- **User-facing behavior:** Synthesizes 16 `SfxType` mono PCM16 22,050 Hz WAVs (`UI_CLICK`, `WHOOSH_LIGHT`, `WHOOSH_HEAVY`, `HIT_LIGHT`, `HIT_HEAVY`, `BLOCK`, `PERFECT_BLOCK`, `SPECIAL`, `EX_BURST`, `COUNTER_HIT`, `SIDESTEP`, `CLASH`, `ULTIMATE`, `KO_BOOM`, `VICTORY_STING`, `DEFEAT_STING`) into `cacheDir/sfx_bank/` with randomized pitch (`0.94f..1.06f`) on impact/whoosh/block/sidestep SFX. Streams an Am–F–G–E7-style bass/arp/kick/hat/snare track whose harmonics, hi-hat, and snare scale with `musicIntensity` (driven by round number, low HP `< 35%`, combos `>= 3`, or ultimate readiness/cut-in). Speaks round/K.O. callouts via `TextToSpeech` (`Locale.US`, pitch `0.86f`, rate `1.06f`).
- **Files / components involved:** `app/src/main/java/com/example/audio/CombatAudioEngine.kt`, `app/src/main/java/com/example/viewmodel/GameViewModel.kt`.
- **Data / APIs it depends on:** `SoundPool`, `AudioTrack`, `AudioAttributes`, `TextToSpeech`, `GameSettings` (`sfxVolume`, `musicVolume`, `announcerEnabled`).
- **Edge cases and current limitations:** TTS init is delayed 400 ms on `Dispatchers.Main` and silently skipped if unavailable. When `musicVolume <= 0.01f`, the music coroutine polls `delay(80L)` without pausing `AudioTrack`. `playSfx` does not wait on `SoundPool.OnLoadCompleteListener`, so very early cold-start SFX may be skipped.
- **Status:** ✅ Working

### 4.12 Touch Controls, Haptics & Keyboard Controls
- **Summary:** Customizable on-screen virtual joystick/action cluster with optional haptics plus full desktop/emulator hardware keyboard mapping.
- **User-facing behavior:** `VirtualJoystick` (`136.dp`) supports walk/dash, flick-up jump, hold-down crouch, and double-tap center (`< 240 ms`, `< 25%` radius) dodge. `CombatActionCluster` provides Light, Heavy, Special, EX, Block (hold), Grab, Step In/Out, optional dedicated Dodge (`dedicatedDodgeButton`), and contextual Aether Burst / Ultimate triggers; scaled by `hudScale` (`0.8..1.2`) and `hudOpacity` (`0.5..1.0`). Haptics (gated by `hapticsEnabled`) trigger on button presses and major callouts (`COUNTER`, `PARRY`, `GUARD BREAK`, `TECH`, `BURST`, `PERFECT`, `WALL`, `CLASH`). Hardware keyboard in `COMBAT` supports: `A/D` or Left/Right (move), `W`/Up (jump/aim up), `Space` (jump), `S`/Down (crouch), `Q/Z` (sidestep `-1`), `E/C` (sidestep `+1`), `Shift` (dodge; `Shift+W/S` sidestep), `J` (light), `K` (heavy), `L` (special), `R` (EX), `I` (block hold), `O` (grab), `B` (burst), `U` (ultimate), `Esc` (pause), `Tab` (reset in Training).
- **Files / components involved:** `app/src/main/java/com/example/ui/components/CombatControlsCluster.kt`, `app/src/main/java/com/example/ui/screens/CombatHudOverlay.kt`, `app/src/main/java/com/example/MainActivity.kt`.
- **Data / APIs it depends on:** `LocalHapticFeedback`, `pointerInput`, `onPreviewKeyEvent`, `FocusRequester`, `GameSettings`.
- **Edge cases and current limitations:** No custom button-position drag/remapping or key-rebinding. Key events are only intercepted when `route == ScreenRoute.COMBAT` and no blocking overlay is open.
- **Status:** ✅ Working

### 4.13 Pre-Match AI Scouting Briefing
- **Summary:** On-demand streaming 3-bullet tactical matchup briefing accessible from Character Select and Stage Select.
- **User-facing behavior:** Tapping `SCOUT` opens `ScoutingModalCard`, streaming a 3-bullet gameplan covering neutral/spacing, countering P2's signature special, and leveraging the selected stage's mechanic. Deduplicates repeated requests using `"${p1.id}_${p2.id}_${stage.id}_${difficulty.name}"`. Supports retry on error/timeout.
- **Files / components involved:** `app/src/main/java/com/example/ai/FightCoachViewModel.kt` (`scoutMatchup`, `ScoutingUiState`), `app/src/main/java/com/example/ui/screens/CharacterSelectScreen.kt` (`ScoutingModalCard`), `app/src/main/java/com/example/ui/screens/StageSelectScreen.kt`.
- **Data / APIs it depends on:** `Firebase.ai` (`gemini-4-carbon` high thinking, 35 s timeout -> `gemini-3.5-flash-lite` minimal thinking, 25 s timeout), `INTERNET`, App Check.
- **Edge cases and current limitations:** Requires network connectivity and valid App Check attestation; returns error state offline. Not persisted across sessions.
- **Status:** ✅ Working

### 4.14 Post-Match Grading & AI Fight Coach
- **Summary:** Deterministic `S`/`A`/`B`/`C` match grading, telemetry summary, automatic streaming AI analysis, rematch habit comparison, and follow-up chat.
- **User-facing behavior:** After `MATCH_OVER` (85-frame delay), `PostMatchScreen` displays winner/loser outcome, Arcade Champion banner (when clearing stage index 3), fighter portraits, stats, accuracy %, and grade (`computeMatchGrade`: base 55 win / 20 loss + round diff + max combo + parries + counter-hits + accuracy; `S` requires win and `>= 90`). Automatically calls `FightCoachViewModel.analyzeMatch(telemetry)` which streams a 3-section critique citing exact numbers. On rematch (`prepareForRematch()`), preserves `priorMatchTelemetry` so the coach compares habit changes. Users can ask follow-up questions in chat (clamped to `MAX_FOLLOW_UP_PAIRS = 6` while preserving the initial telemetry turn).
- **Files / components involved:** `app/src/main/java/com/example/ai/FightCoachViewModel.kt`, `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt`.
- **Data / APIs it depends on:** `MatchTelemetry`, `CoachUiState`, `CoachMessage`, `Firebase.ai` (`gemini-4-carbon` -> `gemini-3.5-flash-lite`).
- **Edge cases and current limitations:** `matchKey` (`p1_p2_seconds_damage_whiffs`) omits `stageId` and `p1Won`. During primary-to-fallback retry, `ScoutingUiState`/`CoachUiState` does not reset back to `Loading` before the first fallback chunk arrives.
- **Status:** ✅ Working

### 4.15 AI Art Studio (Nano Banana 3)
- **Summary:** In-app modal for generating, conversationally editing, undoing, inspecting, equipping, and reverting custom artwork across 4 modes.
- **User-facing behavior:** Opened from Main Menu (`KEY_ART` with pre-populated `FEATURED_ANDROID_CLASH_PROMPT` and `UE5_CINEMATIC`), Character Select (`FIGHTER_PORTRAIT`, 1:1), Stage Select (`ARENA_CONCEPT`, 16:9), or Post-Match (`VICTORY_POSTER`, 16:9 stamped with exact match stats and grade). Offers 6 `ArtStylePreset` options (`UE5_CINEMATIC`, `ARCADE_KEY_ART`, `REALISTIC_CINEMATIC`, `CYBER_ANIME`, `COMIC_INK`, `NEON_HOLOGRAM`), freeform prompt/twist input, mode-specific quick-edit chips (4 per mode), image-to-image `EDIT IMAGE` with 2-step undo stack (`MAX_UNDO_DEPTH = 2`), generation cancellation, and `SAVE`/`REVERT` controls. Saving writes PNGs to `filesDir/ai_art/` and immediately equips them on menus/cards/HUD/splash/VS banner.
- **Files / components involved:** `app/src/main/java/com/example/ai/ArtStudioViewModel.kt`, `app/src/main/java/com/example/ui/components/ArtStudioModal.kt`, `app/src/main/java/com/example/ai/BundledArtCatalog.kt`.
- **Data / APIs it depends on:** `Firebase.ai` (`gemini-nano-banana-3` -> `gemini-nano-banana-2.1`, 60 s timeout each), `ResponseModality.IMAGE`, `ImageConfig` (`LANDSCAPE_16x9`, `SIZE_1K` for wide modes; omitted for 1:1), `BitmapFactory`, `filesDir/ai_art/`.
- **Edge cases and current limitations:** Image generation requires Firebase Blaze billing/quota; error messages append a Blaze hint when billing/quota keywords appear. Only one `poster_last.png` is stored (overwritten on each poster save). See Section 9 for brief `successState` vs `activeSuccess` switching discrepancy in `ArtStudioModal.kt`.
- **Status:** ✅ Working

### 4.16 Zero-Permission Artwork Sharing
- **Summary:** Exports the currently viewed Art Studio bitmap to a temporary PNG and invokes Android's native share chooser via `FileProvider`.
- **User-facing behavior:** Tapping Share in `ArtStudioModal` compresses the active `ArtGenUiState.Success` bitmap to PNG inside `cacheDir/shared_art/aether_clash_<mode>_<sanitizedId>.png`, prunes the cache to the 8 most recent files (`MAX_CACHED_SHARES = 8`), and launches `Intent.createChooser(ACTION_SEND)` with `FLAG_GRANT_READ_URI_PERMISSION`. Displays a status banner if export or chooser launch fails.
- **Files / components involved:** `app/src/main/java/com/example/ai/ArtShareHelper.kt`, `app/src/main/java/com/example/ai/ArtStudioViewModel.kt` (`shareCurrentArt`), `app/src/main/res/xml/file_paths.xml`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/MainActivity.kt`.
- **Data / APIs it depends on:** `androidx.core.content.FileProvider`, `ClipData.newRawUri`, `Intent.ACTION_SEND`, `cacheDir/shared_art/`. No storage permissions required.
- **Edge cases and current limitations:** Shares whichever image is currently loaded in `ArtGenUiState.Success` (including unedited bundled presets or unsaved generations). Note: PNG is lossless, so the quality parameter `95` passed to `Bitmap.compress(PNG, 95, out)` is ignored by Android.
- **Status:** ✅ Working

### 4.17 Controls Guide, Settings & Local Persistence
- **Summary:** Reference modal for touch/keyboard mechanics and a 2-column settings screen backed by Jetpack DataStore Preferences.
- **User-facing behavior:** `ControlsGuideModal` lists movement, 3D evasion, offense/cancels, defense/meter breakers, and pause/training shortcuts (reachable from Main Menu and Combat pause menu). `SettingsScreen` (reachable from Main Menu or Combat pause, returning to `settingsReturnRoute`) configures difficulty, 3D render resolution, 3D visual style, stage hazards, training hitboxes, menu cinematic backdrop, SFX volume (plays preview click on release), music volume, voice announcer, haptics, dedicated dodge button, HUD scale (`80%–120%`), HUD opacity (`50%–100%`), and Reset Defaults.
- **Files / components involved:** `app/src/main/java/com/example/ui/components/ControlsGuideModal.kt`, `app/src/main/java/com/example/ui/screens/SettingsScreen.kt`, `app/src/main/java/com/example/data/PlayerPrefsRepository.kt`, `app/src/main/java/com/example/viewmodel/GameViewModel.kt`.
- **Data / APIs it depends on:** `androidx.datastore.preferences` (`aether_clash_prefs`), `GameSettings`, `FighterRecord`, `ArcadeProgress`.
- **Edge cases and current limitations:** `onValueChange` on all 4 sliders calls `prefsRepo.saveSettings(...)` on every drag tick (see Section 9). No option exists to clear fighter records, arcade progress, or cleared combo trials.
- **Status:** ✅ Working

---

## 5. UI / UX

### Screen-by-Screen Inventory & Routes
Routing is driven by `ScreenRoute` in `MainActivity.kt` (`AetherClashRoot`).

| Route / Overlay | Composable & File | Purpose | Back Behavior (`BackHandler`) | GL Rendering |
| :--- | :--- | :--- | :--- | :--- |
| `ScreenRoute.MAIN_MENU` | `MainMenuScreen` (`ui/screens/MainMenuScreen.kt`) | Title, career/trial summary, Featured Clash CTA, Continue Arcade (when saved mid-run), Arcade/Versus/Training mode buttons, backdrop toggle, showcase cycle, Controls, Art Studio, Settings | Closes `ControlsGuideModal` if open; otherwise default Activity back | Active only when `!menuCinematicBackdrop` or `pendingVsClash != null` |
| `ScreenRoute.CHARACTER_SELECT` | `CharacterSelectScreen` (`ui/screens/CharacterSelectScreen.kt`) | 3D fighter turntable + move preview on left; P1/CPU toggle, Swap, Random, Difficulty, featured cards + 4-column classic roster grid, stats, records, trial count, Frame Data, Scout, Art Studio on right | Closes `FrameDataSideSheet` or `ScoutingModalCard` if open; else `MAIN_MENU` | Active (`CharacterTurntable`) |
| `ScreenRoute.STAGE_SELECT` | `StageSelectScreen` (`ui/screens/StageSelectScreen.kt`) | Matchup chip, Random, Scout, Art Studio, Fight CTA, 4-column `LazyVerticalGrid` with full-span featured `ruined_sector` card | Closes `ScoutingModalCard` if open; else `CHARACTER_SELECT` | Active (`MenuShowcase`) |
| `ScreenRoute.COMBAT` | `CombatHudOverlay` (`ui/screens/CombatHudOverlay.kt`) | Health/trailing/guard/stamina/ultimate bars with portraits, round pips, timer, pause button, combo badges, impact callouts, projected floating text, radial flash, intro legend, Training panels, touch controls, pause menu | Closes `ControlsGuideModal` -> `FrameDataSideSheet` -> calls `onTogglePause()` | Active (`LiveCombat`) |
| `ScreenRoute.POST_MATCH` | `PostMatchScreen` (`ui/screens/PostMatchScreen.kt`) | Match verdict, Arcade Champion banner, grade badge (`S`/`A`/`B`/`C`), telemetry chips, career record, Poster Studio/Rematch/Next/Practice/Fighters/Menu buttons on left (44%); streaming AI Coach + follow-up chat on right | Navigates to `MAIN_MENU` | Paused |
| `ScreenRoute.SETTINGS` | `SettingsScreen` (`ui/screens/SettingsScreen.kt`) | 2-column scrollable settings + Reset Defaults + keyboard reference footer | Returns to `settingsReturnRoute` (`MAIN_MENU` or `COMBAT`) | Paused |
| Overlay (splash) | `LaunchSplashOverlay` (`ui/components/CinematicOverlays.kt`) | 1,150 ms startup key-art splash with progress bar | Skips splash | Paused |
| Overlay (VS banner) | `VsClashBannerOverlay` (`ui/components/CinematicOverlays.kt`) | 1,100 ms pre-match matchup banner | Skips banner and calls `onComplete()` | Active (`MenuShowcase` shader warmup) |
| Overlay (modal) | `ArtStudioModal` (`ui/components/ArtStudioModal.kt`) | AI art generation, editing, undo, save, share, revert (max width `880.dp`) | Cancels active generation if loading, then closes | Paused |
| Overlay (modal) | `ControlsGuideModal` (`ui/components/ControlsGuideModal.kt`) | Scrollable 4-section combat/controls reference (`74%` W × `84%` H) | Handled by host (`MainMenuScreen` / `CombatHudOverlay`) | Host-dependent |
| Overlay (modal) | `ScoutingModalCard` (`ui/screens/CharacterSelectScreen.kt`) | Streaming AI pre-match scouting card (`68%` W × `72%` H) | Handled by host (`CharacterSelectScreen` / `StageSelectScreen`) | Host-dependent |
| Overlay (drawer) | `FrameDataSideSheet` (`ui/components/TrainingHudPanels.kt`) | Right-docked frame-data list (`54%` W, `310.dp..420.dp`) | Handled by host (`CharacterSelectScreen` / `CombatHudOverlay`) | Host-dependent |

### Component Library & Design System
- **Material 3 primitives used:** `Surface`, `Button`, `OutlinedButton`, `IconButton`, `OutlinedTextField`, `Slider`, `Switch`, `CircularProgressIndicator`, `LinearProgressIndicator`, `Icon`, `Text`, `MaterialTheme`.
- **Reusable custom components (`app/src/main/java/com/example/ui/components/`):**
  - `CinematicOverlays.kt`: `FighterPortraitVisual`, `LaunchSplashOverlay`, `VsClashBannerOverlay`, `KeyArtBackdropImage` (internal).
  - `CombatMeterBars.kt`: `FighterStatusBar`, `RoundPips`, `ComboBadge`, `CombatImpactCallout`, `IntroControlLegend`, `ProjectedFloatingTextLayer`, `TimedFloatingText`.
  - `CombatControlsCluster.kt`: `VirtualJoystick`, `CombatActionCluster`.
  - `TrainingHudPanels.kt`: `TrainingHudBar`, `TrainingInputHistoryTape`, `TrainingComboTrialCard`, `FrameDataSideSheet`.
  - `ControlsGuideModal.kt`: `ControlsGuideModal`.
  - `ArtStudioModal.kt`: `ArtStudioModal`.
- **Cross-screen shared composables in `ui/screens/CharacterSelectScreen.kt`:** `FighterPortraitEmblem` (Canvas procedural vector emblem for all 10 `FighterSilhouette` values), `ScoutingModalCard`.

### Color Palette (`app/src/main/java/com/example/ui/theme/Color.kt` & `Theme.kt`)
Dark-only theme (`AetherDarkColorScheme`); no light theme or Android 12+ dynamic color is enabled.

| Token | Hex | `AetherDarkColorScheme` Role / Usage |
| :--- | :--- | :--- |
| `ObsidianVoid` | `#07090F` | `background`, `onPrimary`, `onTertiary`, scrims, window background |
| `ObsidianSurface` | `#101524` | `surface`, cards, modals, HUD panels |
| `ObsidianElevated` | `#182036` | `surfaceVariant`, inner chips, unselected controls |
| `ObsidianOutline` | `#2B3759` | `outline`, 1–1.5 dp card borders |
| `AetherCyan` | `#00E5FF` | `primary`, P1 highlights, primary info accents |
| `AetherCyanDark` | `#0097B2` | `primaryContainer` |
| `CrimsonStrike` | `#FF2A55` | `secondary`, `error`, P2/CPU highlights, warnings, negative frame advantage |
| `CrimsonDark` | `#9E1130` | `secondaryContainer` |
| `SolarGold` | `#FFB800` | `tertiary`, arcade/champion/difficulty/combo/featured accents |
| `EmeraldGuard` | `#00E676` | Positive frame advantage, saved/cleared/mastered/guard accents |
| `SkyGuard` | `#38BDF8` | Guard/shield UI in `CombatControlsCluster.kt` |
| `VioletPlasma` | `#A855F7` | AI Art Studio and Visual Style accents |
| `TextPrimary` | `#F4F7FF` | `onBackground`, `onSurface`, `onPrimaryContainer`, `onSecondary`, `onSecondaryContainer`, `onError` |
| `TextSecondary` | `#9AA8C7` | `onSurfaceVariant`, subtitles, secondary labels |
| `TextMuted` | `#63708F` | Defined in `Color.kt` (not mapped into `AetherDarkColorScheme`) |

Note: `Color.White` and `Color.Transparent` are also used directly across composables; `CharacterSelectScreen.kt` lines 953–954 contain the only literal `Color(0xFFC2CCD9)` hex outside `Color.kt`. `res/values/colors.xml` defines `obsidian_void` (`#FF07090F`) and `aether_cyan` (`#FF00E5FF`), though `themes.xml` and `ic_launcher_background.xml` inline `#07090F`.

### Typography (`app/src/main/java/com/example/ui/theme/Type.kt`)
Two locally bundled `.ttf` fonts: `app/src/main/res/font/orbitron.ttf` (`OrbitronFontFamily`, mapped to `Normal` and `Bold`) and `app/src/main/res/font/plus_jakarta_sans.ttf` (`PlusJakartaFontFamily`, mapped to `Normal`, `Medium`, `Bold`). `⚠️ UNCLEAR — verify` whether these `.ttf` binaries are variable or static-weight fonts (no `FontVariation.Settings` is declared).

| Style | Font Family | Weight | Size | Line Height | Letter Spacing |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `displayLarge` | Orbitron | Bold | `36.sp` | `42.sp` | `1.5.sp` |
| `displayMedium` | Orbitron | Bold | `26.sp` | `32.sp` | `1.sp` |
| `headlineMedium` | Orbitron | Bold | `20.sp` | `26.sp` | `0.8.sp` |
| `titleLarge` | Orbitron | Bold | `16.sp` | `22.sp` | `0.6.sp` |
| `titleMedium` | Plus Jakarta Sans | Bold | `14.sp` | `20.sp` | `0.2.sp` |
| `bodyLarge` | Plus Jakarta Sans | Normal | `15.sp` | `22.sp` | default |
| `bodyMedium` | Plus Jakarta Sans | Normal | `13.sp` | `19.sp` | default |
| `labelLarge` | Orbitron | Bold | `12.sp` | `16.sp` | `0.8.sp` |
| `labelSmall` | Plus Jakarta Sans | Bold | `11.sp` | `14.sp` | `0.4.sp` |

Note: Some compact HUD/training labels override `fontSize` inline down to `9.sp` or `10.sp` (e.g., `TrainingHudPanels.kt`, `CinematicOverlays.kt`).

### Spacing Scale & Shapes
- No centralized `Dimens.kt` or `Shape.kt` exists; `MaterialTheme.shapes` uses M3 defaults.
- **Common spacing:** `4.dp`, `6.dp`, `8.dp`, `10.dp`, `12.dp`, `14.dp`, `16.dp`, `20.dp`, `24.dp`.
- **Common corner radii:** `4.dp`–`6.dp` (badges/chips), `8.dp`–`10.dp` (buttons/sub-cards), `12.dp`–`16.dp` (main cards/modals), `CircleShape` (portraits/action buttons).
- **Border strokes:** `1.dp`–`2.dp` `BorderStroke` outlining nearly all cards and buttons.

### Layout Patterns & Responsiveness
- **Orientation lock:** `android:screenOrientation="sensorLandscape"` with `android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden"` (`AndroidManifest.xml`).
- **Edge-to-edge & insets:** `enableEdgeToEdge` with transparent dark system bars; system navigation bars are hidden with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`. Screens apply `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)`.
- **Grid & pane patterns:**
  - `MainMenuScreen`: Left control rail (`weight(1f, fill = false)`, `widthIn(max = 380.dp)`, vertically scrollable) over backdrop.
  - `CharacterSelectScreen`: Open left 3D turntable; right panel (`fillMaxWidth(0.56f)`) using `BoxWithConstraints` + vertical scroll; classic roster uses `classicFighters.chunked(4)` rows.
  - `StageSelectScreen`: `LazyVerticalGrid(columns = GridCells.Fixed(4))` with featured `ruined_sector` spanning `GridItemSpan(4)` (`112.dp` tall) and classic cards `96.dp` tall.
  - `PostMatchScreen`: Fixed horizontal split (`0.44f` left / remaining right).
  - `SettingsScreen`: Fixed 2-column horizontal split (`weight(1f)` / `weight(1f)`), vertically scrollable.
  - `ArtStudioModal`: `widthIn(max = 880.dp)` two-pane modal.
- **Responsiveness status:** Optimized for phone/tablet landscape. `WindowSizeClass` canonical switching (e.g., `NavigationRail`, portrait fallback, or adaptive grid column count) is not implemented; narrow multi-window/split-screen widths can crowd fixed 2-column/4-column layouts.

### Accessibility Notes
- **Touch targets:** Buttons, `IconButton`s, and selectable `Surface` chips generally enforce `48.dp` height/size (`Modifier.size(48.dp)`, `height(48.dp)`, or `defaultMinSize(minHeight = 48.dp)` + `minimumInteractiveComponentSize()`).
- **Content descriptions & semantics:** Functional `IconButton`s and `Image`s specify `contentDescription` (decorative icons pass `null`). Custom `pointerInput` action buttons in `CombatControlsCluster.kt` expose `semantics { role = Role.Button; contentDescription = label }`. `VirtualJoystick` does not expose custom accessibility semantics.
- **Keyboard navigation:** Full combat keyboard controls in `MainActivity.kt` via `.focusRequester(focusRequester).focusable().onPreviewKeyEvent(...)`. Non-combat menu keyboard traversal relies on default Compose focus behavior (`⚠️ UNCLEAR — verify` focus order across custom `clickable` `Surface` cards).
- **Test tags:** 90 `Modifier.testTag(...)` annotations exist across `app/src/main/java/com/example/`.
- **Contrast:** High-contrast primary white/cyan/gold on `#07090F`/`#101524`. Small `9.sp–10.sp` labels and `TextSecondary` (`#9AA8C7`) / low-opacity HUD states (`hudOpacity = 0.5f`) over bright 3D scenes have not been instrumentally audited for WCAG ratios (`⚠️ UNCLEAR — verify`).
- **RTL:** `android:supportsRtl="true"` is declared, with `Icons.AutoMirrored` used for directional back/send/arrow icons.

### Animations & Transitions
- `AnimatedVisibility` fade-ins/fade-outs on `LaunchSplashOverlay` (exit `340 ms`), `VsClashBannerOverlay` (`180 ms` in / `220 ms` out), and `MainMenuScreen` backdrop (`420 ms` in / `360 ms` out).
- `LaunchSplashOverlay`: `Animatable` zoom (`1.0f -> 1.06f`, `1200 ms`), title fade (`380 ms`), linear progress bar (`1080 ms`).
- `VsClashBannerOverlay`: `spring` slide (`DampingRatioLowBouncy`) and VS badge scale (`0.25f -> 1f`, `DampingRatioMediumBouncy`), plus `1040 ms` linear progress bar.
- `MainMenuScreen`: `BreathingKeyArtBackdrop` continuous `rememberInfiniteTransition` zoom/drift.
- `CombatHudOverlay`: Infinite pulsing scale (`0.96f..1.07f`, `450 ms` reverse) when Ultimate is ready; `slideInHorizontally`/`slideOutHorizontally` on `FrameDataSideSheet` (also on `CharacterSelectScreen`).
- `ArtStudioModal`: Shimmer loading placeholder (`ArtStudioLoadingShimmer`).
- No animated transition is applied between top-level `ScreenRoute` branches in `MainActivity.kt` (except `VsClashBannerOverlay` before combat).

### Overall Look and Feel
- **Tone & visual style:** High-contrast dark sci-fi / cyberpunk esports arcade.
- **Density:** Information-dense on Character Select, Stage Select, Post-Match, and Training HUD; cleaner focal framing on Main Menu and Launch Splash (dark left-third safe zone for typography over center-right clash art).
- **Surface language:** Semi-transparent obsidian glass panels (`alpha` `0.82f–0.94f`) framed by crisp `1.dp–1.5.dp` neon borders (`AetherCyan`, `CrimsonStrike`, `SolarGold`, `VioletPlasma`, `EmeraldGuard`), Orbitron all-caps display headings, and Plus Jakarta Sans body copy.

---

## 6. Data & State

### Core Data Models (`app/src/main/java/com/example/model/`)
All data classes with `FloatArray` fields (`FighterSpec`, `StageSpec`, `ProjectileState`, `HitSparkEvent`, `CombatVfxEvent`) override `equals`/`hashCode` by `id`. `CombatSnapshot` overrides `equals`/`hashCode` by object identity (`===` / `System.identityHashCode`) so every emitted 60 Hz frame is distinct without deep structural comparison.

**`FighterSpec` (`FighterCatalog.kt`)**

| Field | Type | Notes |
| :--- | :--- | :--- |
| `id`, `name`, `style`, `visualMotif` | `String` | Catalog key and display copy |
| `signatureSpecialName`, `signatureSpecialDesc`, `ultimateName` | `String` | Move display metadata |
| `silhouette` | `FighterSilhouette` | 10-value enum |
| `specialStyle` | `SpecialStyle` | 10-value enum |
| `maxHealth`, `moveSpeed`, `lightDamage`, `heavyDamage`, `specialDamage`, `ultimateDamage`, `attackReach` | `Float` | Combat tuning stats |
| `statHealth`, `statPower`, `statSpeed`, `statReach` | `Int` | 1–10 UI rating bars |
| `accentColor` | `Color` | Compose UI accent |
| `skinRgb`, `primaryOutfitRgb`, `secondaryTrimRgb`, `energyRgb` | `FloatArray` | 3-float sRGB `[0..1]` arrays |
| `metalness`, `roughness` | `Float` | PBR shader parameters |
| `bodyScale` | `FloatArray` | `[width, height, depth]` |

**`StageSpec` & `StageMechanic` (`StageCatalog.kt`, `CombatModels.kt`)**

| Model | Field | Type | Notes |
| :--- | :--- | :--- | :--- |
| `StageSpec` | `id`, `name`, `subtitle`, `environmentDetails` | `String` | Stage metadata |
| `StageSpec` | `themeType` | `StageThemeType` | 13-value enum |
| `StageSpec` | `particleType` | `AmbientParticleType` | 13-value enum |
| `StageSpec` | `badgeColor` | `Color` | Compose accent |
| `StageSpec` | `skyTopRgb`, `skyBottomRgb`, `fogColorRgb`, `floorColorRgb`, `floorGridRgb`, `keyLightRgb`, `rimLightRgb`, `ambientRgb`, `particleRgb` | `FloatArray` | 3-float sRGB arrays |
| `StageSpec` | `fogDensity`, `floorReflectivity`, `floorRoughness` | `Float` | Rendering parameters |
| `StageSpec` | `mechanic` | `StageMechanic` | Default tournament physics |
| `StageMechanic` | `hazardType` | `EnvironmentHazardType` | `NONE`, `EDGE_HEAT`, `LOW_GRAVITY` |
| `StageMechanic` | `gravity` | `Float` | Default `-0.026f` |
| `StageMechanic` | `edgeDamagePerSecond` | `Float` | Default `0f` |
| `StageMechanic` | `description` | `String` | Display caption |

**`FighterState` (`CombatModels.kt`)**

| Field | Type | Default / Notes |
| :--- | :--- | :--- |
| `fighter` | `FighterSpec` | Immutable fighter spec |
| `x`, `y`, `z`, `vx`, `vy`, `vz` | `Float` | World position and velocity |
| `facing` | `Float` | `1f` or `-1f` |
| `health`, `trailingHealth` | `Float` | Default `fighter.maxHealth` |
| `stamina`, `guardMeter`, `ultimateMeter` | `Float` | `100f`, `100f`, `0f` |
| `guardCooldownFrames` | `Int` | `0` |
| `action`, `prevAction` | `ActionType` | 29-value enum with `startupFrames`, `activeFrames`, `recoveryFrames`, `isAttack`, `staminaCost` |
| `prevActionFrame`, `blendFrames`, `actionFrame` | `Int` | Animation frame and blend counters |
| `hitConnectedThisAction`, `airSpecialUsed`, `isGrounded` | `Boolean` | Action flags |
| `hitsLandedThisAction`, `juggleHits`, `comboCount`, `comboResetTimer` | `Int` | Hit/combo counters |
| `comboDamage` | `Float` | Accumulated combo damage |
| `blockStartFrame`, `perfectBlockFlashFrames`, `counterHitFrames`, `roundsWon`, `invulnerableFrames` | `Int` | Defense and round counters |
| `recoilPitch`, `auraPulse` | `Float` | Visual feedback scalars |
| `trailSamples` | `List<FighterTrailSample>` | Afterimage pose ring |

Computed getters on `FighterState`: `healthFraction`, `trailingHealthFraction`, `staminaFraction`, `guardFraction`, `ultimateFraction`, `isExReady` (`>= 35f`), `isBurstReady` (`>= 50f`), `isUltimateReady` (`>= 100f`).

**`CombatSnapshot` (`CombatModels.kt`)**

| Field | Type | Notes |
| :--- | :--- | :--- |
| `p1`, `p2` | `FighterState` | Both fighter states |
| `stage` | `StageSpec` | Active stage |
| `phase` | `MatchPhase` | `INTRO`, `FIGHTING`, `ROUND_END`, `MATCH_OVER` |
| `roundNumber`, `timerSeconds` | `Int` | 1-based round, countdown seconds |
| `frameTick` | `Long` | Monotonic simulation tick |
| `projectiles` | `List<ProjectileState>` | Active projectiles/beams |
| `cameraShake`, `cameraFocusX`, `introProgress`, `postFxPulse` | `Float` | Camera and post-FX values |
| `cameraCue` | `CameraCueType` | `NEUTRAL`, `GRAB_THROW`, `GUARD_BREAK`, `ULTIMATE_CUTIN`, `KO_FINISH` |
| `cameraCueFrames`, `screenFlashFrames`, `ultimateCutInFrames`, `koSlowMoFrames`, `calloutFrames` | `Int` | Remaining durations |
| `screenFlashColorRgb` | `FloatArray` | 3-float flash color |
| `ultimateCasterIsP1`, `calloutIsP1`, `isPaused` | `Boolean` | Flags |
| `announcementText`, `calloutText` | `String?` | Banner/callout labels |
| `trainingDummyPreset` | `TrainingDummyPreset` | Active dummy behavior |
| `lastFrameAdvantage` | `Int` | Training frame advantage |
| `lastHitDamage` | `Float` | Training last hit damage |
| `debugBoxes` | `List<CombatBox>` | Hitboxes/hurtboxes (`HURTBOX`, `HITBOX`, `STARTUP`, `INVULNERABLE`, `THROW`) |
| `inputHistory` | `List<InputHistoryEntry>` | Training tape entries (`id`, `label`, `tag`, `frameDelta`) |
| `comboTrial` | `ComboTrialState?` | Active combo trial state (`null` outside Training) |
| `lastTelemetry` | `MatchTelemetry?` | Populated on `MATCH_OVER` |

**`MatchTelemetry`, `ProjectileState`, `HitSparkEvent`, `CombatVfxEvent`, `PlayerInputState` (`CombatModels.kt`)**

| Model | Fields & Types |
| :--- | :--- |
| `MatchTelemetry` | `p1FighterId: String`, `p2FighterId: String`, `stageId: String`, `difficulty: Difficulty`, `gameMode: GameMode`, `p1Won: Boolean`, `p1RoundsWon: Int`, `p2RoundsWon: Int`, `p1DamageDealt: Float`, `p2DamageDealt: Float`, `p1MaxCombo: Int`, `p1LightHits: Int`, `p1HeavyHits: Int`, `p1SpecialsUsed: Int`, `p1SpecialsHit: Int`, `p1GrabsLanded: Int`, `p1UltimatesUsed: Int`, `p1BlocksSucceeded: Int`, `p1PerfectBlocks: Int`, `p1WhiffedAttacks: Int`, `totalMatchSeconds: Int`, `timeBonus: Int`, `p1CounterHits: Int`, `p1ExSpecialsUsed: Int`, `p2LightHits: Int`, `p2HeavyHits: Int`, `p2SpecialsUsed: Int`, `p2SpecialsHit: Int`, `p2BlocksSucceeded: Int`, `p2WhiffedAttacks: Int` |
| `ProjectileState` | `id: Int`, `ownerIsP1: Boolean`, `x/y/z/vx/vy/vz/radius/damage: Float`, `colorRgb: FloatArray`, `isBeam/isEx/reflectedOnce: Boolean`, `lifeFrames/maxLifeFrames: Int` |
| `HitSparkEvent` | `id: Int`, `x/y/z: Float`, `colorRgb: FloatArray`, `intensity: Float`, `isBlock/isPerfectBlock: Boolean` |
| `CombatVfxEvent` | `id: Int`, `type: CombatVfxType` (`SHOCKWAVE_RING`, `DUST_PUFF`, `FLOOR_CRACK`, `FLOATING_TEXT`), `x/y/z/scale: Float`, `colorRgb: FloatArray`, `label: String` |
| `PlayerInputState` | `moveX: Float`, `jumpPressed`, `upHeld`, `crouchHeld`, `dodgeTrigger`, `blockHeld`, `lightPressed`, `heavyPressed`, `specialPressed`, `exSpecialPressed`, `grabPressed`, `ultimatePressed`, `burstPressed: Boolean`, `sidestepDir: Float` |
| `ComboTrialSpec` | `id: String`, `title: String`, `steps: List<ActionType>`, `stepLabels: List<String>` |
| `ComboTrialState` | `trial: ComboTrialSpec`, `trialIndex/totalTrials/completedSteps/clearedCount/justClearedFrames: Int` |
| `FrameDataEntry` | `title: String`, `action: ActionType`, `damageText: String`, `notes: String` |

**Persisted Models (`CombatModels.kt`)**

| Model | Fields & Defaults |
| :--- | :--- |
| `GameSettings` | `difficulty = NORMAL`, `graphicsQuality = HIGH`, `visualStyle = PBR_REALISTIC`, `sfxVolume = 0.85f`, `musicVolume = 0.55f`, `announcerEnabled = true`, `dedicatedDodgeButton = false`, `hudScale = 1.0f`, `hudOpacity = 0.90f`, `stageHazardsEnabled = true`, `trainingShowHitboxes = true`, `menuCinematicBackdrop = true`, `hapticsEnabled = true` |
| `FighterRecord` | `wins: Int = 0`, `losses: Int = 0`, `highestCombo: Int = 0` |
| `ArcadeProgress` | `stageIndex: Int = 0`, `winStreak: Int = 0`, `score: Int = 0`, `bestScore: Int = 0`, `championCleared: Boolean = false`, `fighterId: String = ""` |

**AI UI State Models (`FightCoachViewModel.kt`, `ArtStudioViewModel.kt`)**

- `CoachUiState`: `Idle` | `Loading` | `Streaming(text: String, messages: List<CoachMessage>)` | `Success(messages: List<CoachMessage>)` | `Error(message: String, messages: List<CoachMessage>)`
- `CoachMessage`: `isUser: Boolean`, `text: String`
- `ScoutingUiState`: `Idle` | `Loading` | `Streaming(text: String)` | `Success(text: String)` | `Error(message: String)`
- `ArtGenUiState`: `Idle` | `Loading(mode: ArtMode, targetId: String, statusLabel: String)` | `Success(bitmap: Bitmap, mode: ArtMode, targetId: String, caption: String, modelLabel: String, isSaved: Boolean, canUndo: Boolean, isBundledPreset: Boolean)` | `Error(mode: ArtMode, targetId: String, message: String)`
- `ArtMode`: `KEY_ART` (`isWide = true`), `FIGHTER_PORTRAIT` (`false`), `ARENA_CONCEPT` (`true`), `VICTORY_POSTER` (`true`)

### Storage & Caching
| Location | Mechanism | Contents / Retention |
| :--- | :--- | :--- |
| `filesDir/datastore/aether_clash_prefs.preferences_pb` | Jetpack DataStore Preferences (`PlayerPrefsRepository`) | Settings: `difficulty`, `graphics_quality`, `visual_style`, `sfx_volume`, `music_volume`, `announcer_enabled`, `dedicated_dodge_button`, `hud_scale`, `hud_opacity`, `stage_hazards_enabled`, `training_show_hitboxes`, `menu_cinematic_backdrop`, `haptics_enabled`. Arcade: `arcade_stage_index`, `arcade_win_streak`, `arcade_score`, `arcade_best_score`, `arcade_champion_cleared`, `arcade_fighter_id`. Trials: `cleared_combo_trials` (`StringSet`). Per-fighter: `fighter_wins_<id>`, `fighter_losses_<id>`, `fighter_combo_<id>`. |
| `filesDir/ai_art/` | Raw PNG files (`ArtStudioViewModel`) | `key_art_main.png`, `portrait_<sanitizedId>.png`, `stage_<sanitizedId>.png`, `poster_last.png`. Sampled thumbnail targets on startup: portrait `256px`, stage `512px`, key art `1024px`, inspect `1280px` (note: `decodeSampledBitmap` uses `> maxDimensionPx * 2`, so decoded dimensions can reach up to `2x` target). |
| `cacheDir/shared_art/` | Raw PNG files (`ArtShareHelper`) | `aether_clash_<mode>_<sanitizedId>.png`; pruned to 8 newest files (`MAX_CACHED_SHARES = 8`). |
| `cacheDir/sfx_bank/` | Raw WAV files (`CombatAudioEngine`) | 16 synthesized files named `v1_<sfxtype>.wav` (22,050 Hz mono PCM16); regenerated if byte length differs. |
| `SharedPreferences` (`com.google.firebase.appcheck.debug.store.<persistenceKey>`) | Debug builds only (`AppCheckConfig.kt`) | Key `com.google.firebase.appcheck.debug.DEBUG_SECRET` copied from launch intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN`. |
| Android Backup / Transfer | `data_extraction_rules.xml`, `backup_rules.xml` | API 31+ includes `sharedpref` `.` and `file` `datastore/` (excludes `ai_art/`). API 24–30 `backup_rules.xml` has an empty `<full-backup-content>` element. |

### External Service Calls (Firebase AI Logic)
No HTTP REST endpoints are defined in this repository. All remote calls use `Firebase.ai.generativeModel(...)`.

| Caller & Method | SDK Call | Primary / Fallback Model | Config & Timeout | Payload -> Response |
| :--- | :--- | :--- | :--- | :--- |
| `FightCoachViewModel.scoutMatchup` | `model.generateContentStream(prompt)` | `gemini-4-carbon` / `gemini-3.5-flash-lite` | `ThinkingLevel.HIGH` (35 s) / `ThinkingLevel.MINIMAL` (25 s); shared `systemInstruction` | Text prompt (P1, P2, stats, specials, stage mechanic) -> streamed `GenerateContentResponse.text` chunks |
| `FightCoachViewModel.analyzeMatch` / `askFollowUp` | `model.startChat(history).sendMessageStream(prompt)` | `gemini-4-carbon` / `gemini-3.5-flash-lite` | Same as above; `history` clamped to 14 `Content` items (initial turn + 6 follow-up pairs) | Telemetry prompt (+ optional prior rematch baseline) or user question -> streamed text chunks |
| `ArtStudioViewModel.generateFighterPortrait` | `model.generateContent(prompt)` | `gemini-nano-banana-3` / `gemini-nano-banana-2.1` | `responseModalities = [IMAGE]`, `imageConfig` omitted (1:1 1K baseline); 60 s each | Text prompt with fighter hex palette, motif, style, twist -> first `ImagePart.image` (`Bitmap`) |
| `ArtStudioViewModel.generateKeyArt` / `generateArenaConcept` / `generateVictoryPoster` | `model.generateContent(prompt)` | `gemini-nano-banana-3` / `gemini-nano-banana-2.1` | `responseModalities = [IMAGE]`, `AspectRatio.LANDSCAPE_16x9`, `ImageSize.SIZE_1K`; 60 s each | Text prompt (key art / stage / telemetry poster) -> first `ImagePart.image` (`Bitmap`) |
| `ArtStudioViewModel.editCurrentArt` | `model.generateContent(content { image(bmp); text(prompt) })` | `gemini-nano-banana-3` / `gemini-nano-banana-2.1` | Matches active mode's wide/square config; 60 s each | Multimodal (`Bitmap` + edit instruction with mode guard) -> first `ImagePart.image` (`Bitmap`) |

### State Management Structure
- **`GameViewModel` (`AndroidViewModel`):** Owns `route`, `settingsReturnRoute`, `gameMode`, `settings`, `fighterRecords` (`stateIn` Eagerly), `arcadeProgress` (`stateIn` Eagerly), `clearedComboTrials` (`stateIn` Eagerly), `selectedP1` (default `seraph`), `selectedP2` (default `titan`), `selectedStage` (default `ruined_sector`), `arcadeStageIndex`, `lastCompletedArcadeScore`, `lastCompletedArcadeStreak`, `trainingDummyPreset`, `combatSnapshot`, `lastTelemetry`, `turntablePreviewAction`, `turntablePreviewFrame` (`StateFlow`s), plus `sparkEvents` (buffer 32) and `vfxEvents` (buffer 48) `SharedFlow`s.
- **`FightCoachViewModel` (`ViewModel`):** Owns `uiState: StateFlow<CoachUiState>` and `scoutingState: StateFlow<ScoutingUiState>`, plus in-memory `history`, `displayMessages`, `lastTelemetrySnapshot`, and `priorMatchTelemetry`.
- **`ArtStudioViewModel` (`AndroidViewModel`):** Owns `uiState: StateFlow<ArtGenUiState>`, `fighterPortraits: StateFlow<Map<String, Bitmap>>`, `stageArt: StateFlow<Map<String, Bitmap>>`, `customKeyArt: StateFlow<Bitmap?>`, `statusBanner: StateFlow<String?>`, plus in-memory `undoStack` (max 2) and `inspectSeq: AtomicLong`.
- **Transient UI state:** `turntableFighter`, `artStudioLaunch`, `showLaunchSplash`, `pendingVsClash`, `lastVsClash`, `floatingTexts`, `floatingClockMs`, and keyboard held flags live in `remember` inside `AetherClashRoot`.

### Auth, Permissions & Security Model
- **User authentication:** None. The app is single-user with no accounts or login.
- **App attestation:** Firebase App Check (`AppCheckConfig.kt`). Debug builds install `DebugAppCheckProviderFactory` (accepting `FIREBASE_APPCHECK_DEBUG_TOKEN` via launch `Intent` extra; ignored by Secrets plugin in `app/build.gradle.kts`). Release builds look up string resource `recaptcha_site_key` (defined in `app/src/main/res/values/firebase_applet_config.xml`) and install `RecaptchaAppCheckProviderFactory`.
- **Manifest permissions:** `android.permission.INTERNET` only (install-time normal permission). No runtime/dangerous permissions (`CAMERA`, `RECORD_AUDIO`, `READ_MEDIA_*`, `LOCATION`, `VIBRATE`) are declared or requested.
- **File sharing:** Non-exported `FileProvider` (`${applicationId}.fileprovider`, `grantUriPermissions="true"`) exposing `cache-path` `shared_art/` and `files-path` `ai_art/`. Filenames are sanitized against `[^a-z0-9_]` to prevent path traversal.
- **Secrets:** `.env` is gitignored; `.env.example` documents that no `GEMINI_API_KEY` is required.

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- **JDK:** Java 17 or 21 recommended for Gradle 9.3.1 (bytecode targets Java 11; Foojay resolver is configured in `settings.gradle.kts`).
- **Android SDK:** `ANDROID_SDK_ROOT` (or `ANDROID_HOME`) pointing to an SDK with Platform API 36 (minor 1) and matching Build-Tools. Do **not** create `local.properties` when working inside the AI Studio cloud build environment.
- **Device / Emulator:** Physical Android device or emulator running API 24+ with OpenGL ES 3.0 support (only needed to run/install the APK; unit tests run fully offline on the JVM).
- **Firebase (optional for offline builds, required for live AI):** `app/google-services.json` is already provisioned. Because `googleServices.missing.passthrough=true` and `missingGoogleServicesStrategy = WARN`, local builds still compile if it is absent, though AI calls require a valid Firebase project with AI Logic enabled (and Blaze billing for image generation).

### Install Steps
There is no separate `npm install` or package-sync step; Gradle downloads dependencies automatically on the first build:
```bash
# Optional: make the Gradle wrapper executable if needed
chmod +x ./gradlew

# Ensure no uncommitted secrets are added; .env is optional (empty template in .env.example)
# In AI Studio, debug.keystore is automatically provisioned from debug.keystore.base64 before build.
```
If building locally outside AI Studio without `debug.keystore`, decode or generate one matching `signingConfigs.debugConfig` in `app/build.gradle.kts` (`storePassword/keyPassword = "android"`, `keyAlias = "androiddebugkey"`).

### Dev Server Command
**Not applicable** — this is a native Android application, not a web server. To run interactively:
- In **Android Studio:** Open the repository root, wait for Gradle sync, select an API 24+ device/emulator, and click **Run (`app`)**.
- In **AI Studio:** The streaming Android emulator automatically rebuilds and installs the APK after edits complete.
- Via **CLI + local ADB** (on a developer workstation; ADB/emulator are not available inside the AI Studio container):
```bash
./gradlew :app:installDebug
adb shell am start -n com.aistudio.aetherclash.vqrkzm/com.example.MainActivity
# Optional: pass a Firebase App Check debug token on debug launch:
adb shell am start -n com.aistudio.aetherclash.vqrkzm/com.example.MainActivity \
  --es FIREBASE_APPCHECK_DEBUG_TOKEN "<your-debug-token>"
```

### Build Command
```bash
# Debug APK (output: app/build/outputs/apk/debug/app-debug.apk)
./gradlew :app:assembleDebug

# Release APK (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD env vars)
./gradlew :app:assembleRelease

# Release App Bundle (AAB)
./gradlew :app:bundleRelease

# If AGP reports a stale resource merger error, rerun resource tasks instead of `./gradlew clean`:
./gradlew :app:mergeDebugResources --rerun-tasks
```
Avoid `./gradlew clean` unless strictly necessary (slows subsequent incremental builds). Inside AI Studio, use the `compile_applet` tool for routine compilation checks.

### Test Command
```bash
# Run all 56 offline JVM + Robolectric unit tests (no emulator required)
./gradlew :app:testDebugUnitTest

# Run a single test class
./gradlew :app:testDebugUnitTest --tests "com.example.CombatEngineTest"
```
Current test suite (`app/src/test/java/com/example/`, 56 `@Test` methods total):
- `CombatEngineTest.kt` (33 tests) — roster/stage counts, intro/round flow, damage, projectiles, clash, perfect parry & reflect, grab/throw tech, stamina, multi-hit, sweep/launcher, air attacks, stage hazards, guard break, debug boxes, sidestep, 6-frame buffer, EX special, counter-hit, crouch block, input history, combo trials, cancels, wake-up roll, Aether Burst, training reset, wall bounce, perfect KO, training health clamp, difficulty, combo damage, `seraph` and `titan` specials.
- `ExampleRobolectricTest.kt` (15 tests) — context string lookup, `PlayerPrefsRepository` cleared trials, `GameViewModel` showcase/swap/reset/practice/arcade score & progression/featured clash defaults, `computeMatchAccuracyPercent` & `computeMatchGrade`, `CombatGLSurfaceView` `TextureView` superclass check, `ArtStudioViewModel` idle/save/clear/bundled key art inspect, `ArtShareHelper` sanitization/export/pruning.
- `ArtStudioPromptTest.kt` (6 tests) — portrait/arena/victory poster/key art/edit prompts, `rgbToHex`, `artFileName` traversal sanitization, model IDs, transient failure classifier, `UE5_CINEMATIC` preset.
- `CombatArchitectureBoundaryTest.kt` (2 tests) — reflective and source-import assertions that `CombatEngine` has no `android.*` or `androidx.*` dependencies.

Instrumented tests (`connectedAndroidTest`) cannot run here because no `app/src/androidTest/` directory or emulator exists in the container.

### Deployment Target / Process
- **Target:** Android APK / Google Play AAB (`applicationId = "com.aistudio.aetherclash.vqrkzm"`).
- **Signing (`app/build.gradle.kts`):**
  - `debug`: uses `${rootDir}/debug.keystore` (`androiddebugkey` / `android`).
  - `release`: reads `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, with fixed alias `"upload"`. Do not remove or modify `signingConfigs` or `debug.keystore.base64` (required by AI Studio).
- **Release flags:** `isCrunchPngs = false`, `isMinifyEnabled = false`, `dependenciesInfo { includeInApk = false; includeInBundle = true }`.
- **Platform sync:** Keep `app_name` in `app/src/main/res/values/strings.xml` synchronized with `name` in `metadata.json`, and preserve `"MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"` in `metadata.json`.
- **CI/CD:** None present (`⚠️ UNCLEAR — verify` if external release automation exists).

---

## 8. Conventions & Code Style

### Naming Conventions
- **Packages:** Lowercase feature/layer subpackages under `com.example`: `ai`, `audio`, `data`, `engine`, `gl`, `model`, `ui.components`, `ui.screens`, `ui.theme`, `viewmodel`.
- **Files:** `PascalCase.kt` matching the primary class/object or logical group (e.g., `CombatModels.kt`, `TrainingHudPanels.kt`, `CinematicOverlays.kt`).
- **Composables:** `PascalCase` nouns/phrases (`MainMenuScreen`, `FighterStatusBar`, `FrameDataSideSheet`).
- **Functions & variables:** `camelCase`; private backing flows prefixed with `_` (e.g., `_route`, `route`).
- **Constants:** `UPPER_SNAKE_CASE` (`FIXED_STEP_NS`, `PRIMARY_ART_MODEL`, `MAX_UNDO_DEPTH`).
- **Enums:** `PascalCase` enum name, `UPPER_SNAKE_CASE` entries (`ActionType.ANTI_AIR_LAUNCHER`, `ArtMode.KEY_ART`).
- **Test tags:** `snake_case` passed to `Modifier.testTag(...)` (e.g., `settings_back_button`, `stage_card_<id>`, `training_preset_<name>`, `art_studio_generate_button`).
- **Resources:** `snake_case`; generated bundled artwork uses timestamped names `img_<role>_<id>.jpg`; launcher icon vectors use `ic_launcher_*.xml`; string resources use `snake_case` (`app_name`, `recaptcha_site_key`).
- **Unit test names:** `CombatEngineTest.kt` and `CombatArchitectureBoundaryTest.kt` use `camelCase`; `ArtStudioPromptTest.kt` and `ExampleRobolectricTest.kt` use backticked English sentences.

### Folder Organization Rules
- Keep `com.example.engine.CombatEngine` completely free of `android.*` and `androidx.*` imports (enforced by `CombatArchitectureBoundaryTest`).
- Place full-screen destinations in `ui/screens/` and reusable overlays/HUD pieces in `ui/components/` (exception: `FighterPortraitEmblem` and `ScoutingModalCard` currently live in `ui/screens/CharacterSelectScreen.kt`).
- Keep Firebase AI and App Check code inside `com.example.ai/`.
- Keep OpenGL ES 3.0 shaders, meshes, EGL threading, and 3D renderers inside `com.example.gl/`.
- Prefer keeping source files modular (many existing files currently exceed 500 lines; see Section 9).

### Import Ordering & Formatting
- `kotlin.code.style=official` (4-space indentation in Kotlin; 2-space indentation is used in `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts`).
- `android.nonTransitiveRClass=true` (always import `com.example.R` explicitly).
- Imports are generally grouped alphabetically by package (`android.*`, `androidx.*`, `com.example.*`, `com.google.*`, `kotlinx.*`, `java.*`, `kotlin.*`) without wildcard imports, though a few minor ordering inconsistencies exist (e.g., `PostMatchScreen.kt`, `CharacterSelectScreen.kt`).
- No automated formatter (`ktlint`/`spotless`) or static analyzer (`detekt`) is configured.
- Data classes holding `FloatArray` override `equals`/`hashCode` by `id`; `CombatSnapshot` uses referential equality (`===`).

### Commit & Branch Conventions
- `⚠️ UNCLEAR — verify` — there is no `.git/` directory, commit history, `CONTRIBUTING.md`, or PR template in this workspace.

---

## 9. Known Issues, TODOs & Tech Debt

### TODO / FIXME / HACK / XXX Comments
None found (`0` matches across `app/`, `gradle/`, `build.gradle.kts`, and `settings.gradle.kts`).

### `@Suppress` Annotations (4 Total)
| File & Line | Annotation | Reason |
| :--- | :--- | :--- |
| `app/src/main/java/com/example/gl/GlTextureThread.kt:31` | `@Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")` | Uses `java.lang.Object()` monitor lock for `wait()` / `notifyAll()` |
| `app/src/test/java/com/example/CombatEngineTest.kt:1073` | `@Suppress("UNCHECKED_CAST")` | Reflective access to private engine state in test |
| `app/src/test/java/com/example/ExampleRobolectricTest.kt:334` | `@Suppress("UNCHECKED_CAST")` | Reflective test setup/inspection |
| `app/src/test/java/com/example/ExampleRobolectricTest.kt:486` | `@Suppress("UNCHECKED_CAST")` | Reflective test setup/inspection |

### Known Bugs & Rough Edges
1. **Stale `metadata.json` description (`metadata.json:3`):** Says `"8 unique fighters, 12 OpenGL ES arenas"` and omits the AI Art Studio; actual counts are 10 fighters and 13 arenas.
2. **Stale `successState` check in `ArtStudioModal.kt` (`lines 216, 735, 745, 788, 794, 820`):** The Save/Share/Undo bar (`line 439`) guards against stale bitmaps using `activeSuccess` (matching `selectedMode` and `targetId`), whereas the prompt label/placeholder, `NEW GEN` vs `GENERATE` label, `EDIT IMAGE` button, `triggerEdit`, and Quick Edits chips still read `successState`, so during the brief IO decode window after switching targets they can act on or display state from the previous target.
3. **Brittle status banner severity check (`ArtStudioModal.kt:885`):** `val isWarning = statusBanner.startsWith("Could not")` renders `"Generation canceled."` (`ArtStudioViewModel.kt:513`) in green (`EmeraldGuard`) instead of a warning/neutral color.
4. **Hardcoded color literal outside theme (`CharacterSelectScreen.kt:953-954`):** Uses `Color(0xFFC2CCD9)` for `WAR_MACHINE` hydraulic ticks instead of a token in `Color.kt`. Similarly, `themes.xml:5` and `ic_launcher_background.xml:3` inline `#07090F` instead of referencing `@color/obsidian_void`.
5. **Backwards comment and empty backup config (`backup_rules.xml:5-13`):** The template comment claims `backup_rules.xml` is ignored on devices *older* than API 31 (it actually applies to API 30 and lower; `data_extraction_rules.xml` applies to API 31+), and `<full-backup-content>` is empty.
6. **Debug App Check token included in `data_extraction_rules.xml` (`lines 4, 8`):** `<include domain="sharedpref" path="." />` does not exclude `com.google.firebase.appcheck.debug.store.*` on debug builds.
7. **Repeated callout haptic suppression (`CombatHudOverlay.kt:139-140`):** `LaunchedEffect(calloutKey)` keys only on `calloutText`; if two identical callouts occur consecutively without `calloutFrames` hitting 0 in between, the second haptic pulse will not fire.
8. **Static Arcade ladder opponents & missing stage (`GameViewModel.kt:167-177, 700`):** `ARCADE_STAGE_INDICES = listOf(0, 3, 6, 11)` excludes `ruined_sector` (12), and `previewArcadeMatchup` always picks `opponents[0..2]` plus boss `drax` (or `nyx` if P1 is `drax`), excluding `seraph` and `titan` as Arcade opponents.
9. **Uncalled helper (`ArtStudioViewModel.kt:546`):** `clearError()` is never referenced.
10. **Match key collision edge case (`FightCoachViewModel.kt:201`):** `matchKey` omits `stageId` and `p1Won`.
11. **Fallback streaming state transition (`FightCoachViewModel.kt:334-349`):** If primary fails mid-stream and falls back, `uiState`/`scoutingState` keeps partial primary text visible until the first fallback chunk arrives.
12. **Minor indentation drift:** `MainMenuScreen.kt:148` (`Row` unindented inside `Box`) and `CharacterSelectScreen.kt:408` (child `Column` unindented inside scrolling `Column`).
13. **Legacy class name (`CombatGLSurfaceView.kt:47`):** Named `*GLSurfaceView` even though it extends `TextureView`.
14. **Duplicated transient-error classifier:** `FightCoachViewModel.kt:41-53, 321-332` and `ArtStudioViewModel.kt:66-79, 725-740` maintain separate copies (with `404` only in `ArtStudioViewModel`).
15. **Model package imports Compose `Color`:** `FighterCatalog.kt:3` and `StageCatalog.kt:3` import `androidx.compose.ui.graphics.Color`, so only `CombatEngine.kt` (not the entire `model` package) is strictly framework-free.
16. **Low-Sweep hint minor wording mismatch:** `CombatFrameDataCatalog` (`CombatModels.kt:221`) lists `Low Sweep (Down+J)` while `ControlsGuideModal.kt:136` says `Down + Light/Heavy` (`⚠️ UNCLEAR — verify` whether `Down+Heavy` also triggers `LOW_SWEEP` inside `CombatEngine.kt`).

### Incomplete Features
- No local 2-player (gamepad/split-keyboard) or online multiplayer in `VERSUS`.
- No localization: `app/src/main/res/values/strings.xml` contains only `app_name`; all other UI copy is hardcoded English strings in Kotlin.
- No UI option to reset saved `FighterRecord`, `ArcadeProgress`, or `clearedComboTrials`.
- Only 2 of 10 fighters (`seraph`, `titan`) and 1 of 13 stages (`ruined_sector`) ship with pre-bundled raster artwork.
- Only the single most recent victory poster (`poster_last.png`) is saved on disk.
- No Compose UI tests (only JUnit/Robolectric unit tests) despite `ui-test-junit4` being declared in `testImplementation` and `androidTestImplementation`.
- No `WindowSizeClass` / portrait / narrow split-screen adaptation.
- Release builds do not enable R8 shrinking/obfuscation (`isMinifyEnabled = false`).

### Performance Concerns & Large Files
- **60 Hz root recomposition (`MainActivity.kt:142, 309-334`):** `AetherClashRoot` collects `combatSnapshot` (referential equality, emitted at 60 Hz) at the root level and passes `snapshot` as a `LaunchedEffect` key, causing root recomposition on every combat tick.
- **DataStore writes on every slider tick (`GameViewModel.kt:350-358, 376-382`):** `updateSfxVolume`, `updateMusicVolume`, `updateHudScale`, and `updateHudOpacity` call `prefsRepo.saveSettings(next)` on every `Slider.onValueChange` callback instead of persisting only in `onValueChangeFinished`.
- **Bitmap downsampling threshold (`ArtStudioViewModel.kt:676, 696`):** `decodeSampledBitmap` / `decodeSampledResource` stop halving once `dim / sampleSize <= maxDimensionPx * 2`, allowing thumbnails up to 2× larger than the named `*_MAX_PX` constants (4× pixel memory).
- **Muted music loop polling (`CombatAudioEngine.kt:287-292`):** Keeps `AudioTrack` in playing state while polling `delay(80L)` when `musicVolume <= 0.01f`.
- **Unused KSP plugin & `androidTest` deps (`app/build.gradle.kts:6, 135-143`):** KSP is applied with zero active `ksp` processors, adding Gradle configuration/build overhead.
- **Synchronous `commit()` on main thread (`AppCheckConfig.kt:35`):** Debug builds call `prefs.edit().commit()` during `onCreate` (only when the debug intent extra is present).
- **Files exceeding 500 lines (`wc -l`, 22 of 41 Kotlin files; 23,485 lines total):**

| File | Lines | File | Lines |
| :--- | :--- | :--- | :--- |
| `app/src/main/java/com/example/engine/CombatEngine.kt` | 2,047 | `app/src/main/java/com/example/ui/components/CinematicOverlays.kt` | 744 |
| `app/src/main/java/com/example/gl/FighterRenderer3D.kt` | 1,402 | `app/src/main/java/com/example/viewmodel/GameViewModel.kt` | 702 |
| `app/src/test/java/com/example/CombatEngineTest.kt` | 1,250 | `app/src/main/java/com/example/gl/MeshPrimitives.kt` | 699 |
| `app/src/main/java/com/example/gl/CombatGLSurfaceView.kt` | 1,210 | `app/src/main/java/com/example/ui/screens/CombatHudOverlay.kt` | 657 |
| `app/src/main/java/com/example/ui/screens/CharacterSelectScreen.kt` | 1,143 | `app/src/main/java/com/example/model/CombatModels.kt` | 643 |
| `app/src/main/java/com/example/ui/components/ArtStudioModal.kt` | 1,080 | `app/src/main/java/com/example/gl/FighterPoseSolver.kt` | 604 |
| `app/src/main/java/com/example/gl/ArenaRenderer3D.kt` | 1,016 | `app/src/main/java/com/example/ui/components/CombatControlsCluster.kt` | 597 |
| `app/src/main/java/com/example/ai/ArtStudioViewModel.kt` | 853 | `app/src/main/java/com/example/ui/screens/MainMenuScreen.kt` | 591 |
| `app/src/main/java/com/example/MainActivity.kt` | 813 | `app/src/test/java/com/example/ExampleRobolectricTest.kt` | 556 |
| `app/src/main/java/com/example/gl/ShaderProgram.kt` | 791 | `app/src/main/java/com/example/ui/components/CombatMeterBars.kt` | 530 |
| `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt` | 775 | `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt` | 519 |

---

## 10. Open Areas for Improvement

### 🚀 New feature ideas
1. **Local 2-player Versus (gamepad / split keyboard):** Extend `CombatEngine.step` to accept an optional `p2Input: PlayerInputState?` alongside `CombatAiBrain` so `VERSUS` supports two human players on desktop/tablets/controllers.
2. **Saved Victory Poster gallery:** Store multiple timestamped posters in `filesDir/ai_art/` (with a cap and thumbnail strip in `ArtStudioModal`) instead of overwriting `poster_last.png`.
3. **Training record & playback dummy slot:** Add a `RECORD`/`PLAYBACK` dummy preset in `CombatAiBrain` backed by a ring buffer of `PlayerInputState` frames so players can practice punishing specific sequences.
4. **Survival / Endless ladder mode:** Reuse `GameMode` and `CombatEngine` with partial between-match health recovery and persistent high-streak tracking in `PlayerPrefsRepository`.

### ✨ Existing-feature enhancements
5. **Dynamic Arcade ladder & boss rotation:** Include `ruined_sector` (index 12) and shuffle/randomize non-P1 opponents in `GameViewModel.previewArcadeMatchup` (including `seraph` and `titan`, with `titan`/`drax`/`nyx` boss rotation) and persist the ladder opponent IDs for resume.
6. **Static on-hit / on-block advantage in `FrameDataSideSheet`:** Surface computed `onHit` and `onBlock` frame advantage columns and cancel tags per `FrameDataEntry` in `CombatFrameDataCatalog`.
7. **On-demand "Reset Stats / Progress" action:** Add a confirmation dialog in `SettingsScreen` (separate from Reset Defaults) to clear `FighterRecord`, `ArcadeProgress`, or `clearedComboTrials` in `PlayerPrefsRepository`.
8. **Rematch-aware scouting and quick follow-up chips:** Pass recent `FighterRecord` win/loss vs the selected CPU into `FightCoachViewModel.scoutMatchup` and verify/expand preset follow-up prompts on `PostMatchScreen`.

### 🎨 UI polish opportunities
9. **Screen transition animations:** Add subtle crossfades or shared-axis transitions in `MainActivity.kt` when switching between non-combat `ScreenRoute` screens (replacing instant branch swaps).
10. **Theme token cleanup:** Move `Color(0xFFC2CCD9)` (`CharacterSelectScreen.kt:953-954`) and `Color.White` / `Dimens` / `Shapes` into `ui/theme/`, reference `@color/obsidian_void` in `themes.xml` and `ic_launcher_background.xml`, and extract `FighterPortraitEmblem` and `ScoutingModalCard` out of `CharacterSelectScreen.kt` into `ui/components/`.
11. **Typed status banners in `ArtStudioModal`:** Replace `statusBanner: StateFlow<String?>` and `startsWith("Could not")` with a `data class ArtStatusBanner(val message: String, val isWarning: Boolean)` so cancellation and failure messages use accurate semantic colors.
12. **Verify font weights & micro-label readability:** Confirm whether `orbitron.ttf` and `plus_jakarta_sans.ttf` support distinct `Medium`/`Bold` weights (or bundle weight variants / `FontVariation.Settings`), and audit `9.sp–10.sp` labels in `TrainingHudPanels.kt` and `CinematicOverlays.kt` for readability under font scaling.

### 🧭 UX flow improvements
13. **Extract user-facing strings to `strings.xml`:** Migrate hardcoded English UI strings from composables into `app/src/main/res/values/strings.xml` to enable localization and easier copy maintenance.
14. **Add `VirtualJoystick` accessibility semantics & custom touch layout bounds:** Expose TalkBack label/hint semantics on `VirtualJoystick` and document/verify keyboard focus traversal order across menus.
15. **Adaptive grids for narrow/split-screen windows:** Replace `GridCells.Fixed(4)` in `StageSelectScreen.kt` and `chunked(4)` in `CharacterSelectScreen.kt` with width-aware `GridCells.Adaptive` / `BoxWithConstraints` column counts so multi-window and foldable layouts remain usable.
16. **Reset streaming UI during AI fallback:** Emit `Loading` (or a `"Retrying with fallback model..."` indicator) in `FightCoachViewModel.runWithFallback` before invoking `fallbackModel` so partial primary text does not appear frozen.

### 🐛 Likely bug fixes
17. **Use `activeSuccess` consistently in `ArtStudioModal.kt`:** Hoist `activeSuccess` above line 214 and use it for `triggerEdit`, prompt label/placeholder, `NEW GEN` / `GENERATE`, `EDIT IMAGE`, and Quick Edits chips so mode/target switches never target a stale bitmap.
18. **Fix `metadata.json` drift:** Update `metadata.json` description to report 10 fighters, 13 arenas, and the AI Art Studio.
19. **Fix backup rules & exclude debug App Check prefs:** Populate `backup_rules.xml` properly for API 24–30 (correcting its inverted comment) and exclude `com.google.firebase.appcheck.debug.store.*` in `data_extraction_rules.xml` (or restrict `sharedpref` backup explicitly).
20. **Key combat callout haptics on `frameTick` + `calloutText`:** Avoid dropping repeated back-to-back callout haptic pulses in `CombatHudOverlay.kt:139` when the same label triggers consecutively.
21. **Wait for `SoundPool` load readiness & pause muted `AudioTrack`:** Track `OnLoadCompleteListener` in `CombatAudioEngine.kt` and call `track.pause()` / `track.play()` instead of polling an active `AudioTrack` when `musicVolume <= 0.01f`.
22. **Include `stageId` and `p1Won` in `FightCoachViewModel.matchKey`:** Prevent an identical-duration/damage/whiff rematch on another stage from skipping analysis (`FightCoachViewModel.kt:201`). Also verify `Down+Heavy` vs `Down+J` Low Sweep wording in `ControlsGuideModal.kt:136`.

### ⚡ Performance / code-quality wins
23. **Scope `combatSnapshot` collection out of `AetherClashRoot`:** Collect `gameVm.combatSnapshot` inside the `ScreenRoute.COMBAT` child composable (and push snapshots directly to `glView` inside a `LaunchedEffect(glView)` collecting `gameVm.combatSnapshot`) so 60 Hz simulation ticks do not recompose the entire root tree.
24. **Persist slider changes on `onValueChangeFinished`:** Keep live in-memory updates during `onValueChange` and write to `PlayerPrefsRepository` only on `onValueChangeFinished` in `SettingsScreen.kt` / `GameViewModel.kt`.
25. **Fix `decodeSampledBitmap` 2× overshoot:** Check `dim / (sampleSize * 2) >= maxDimensionPx` (or `dim / sampleSize > maxDimensionPx`) so thumbnails stay bounded near `PORTRAIT_THUMB_MAX_PX` / `STAGE_THUMB_MAX_PX` / `KEY_ART_THUMB_MAX_PX`.
26. **Split oversized files (> 1,000 lines):** Modularize `CombatEngine.kt` (physics, hit resolution, projectiles, VFX/telemetry), `FighterRenderer3D.kt` (per-silhouette rig builders), `CombatGLSurfaceView.kt` (FBO targets, `AetherRenderer`, camera), `CharacterSelectScreen.kt`, and `ArtStudioModal.kt` into focused internal helpers under 500 lines.
27. **Deduplicate transient AI failure classifier & remove dead code:** Extract shared `isTransientGeminiFailure` (including `404` as non-transient) for `FightCoachViewModel` and `ArtStudioViewModel`; remove unused `ArtStudioViewModel.clearError()`, disable the unused `google.devtools.ksp` plugin while no `ksp` deps are active, and fix minor indentation drift in `MainMenuScreen.kt:148` and `CharacterSelectScreen.kt:408`.
28. **Add Robolectric Compose UI smoke tests:** Use the already-declared `androidx.compose.ui:ui-test-junit4` dependency to test critical UI journeys (splash skip, menu -> character select -> stage select, settings toggle, Art Studio mode switch) against existing `testTag`s.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
| :--- | :--- |
| App name / launcher label | `app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `metadata.json` |
| `applicationId`, SDK versions, dependencies, signing | `app/build.gradle.kts`, `gradle/libs.versions.toml` |
| Orientation lock, permissions, `FileProvider` | `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml` |
| Adaptive launcher icon | `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`, `app/src/main/res/drawable/ic_launcher_*.xml` |
| Navigation routes & overlay wiring | `app/src/main/java/com/example/MainActivity.kt` (`AetherClashRoot`) |
| Hardware keyboard bindings | `app/src/main/java/com/example/MainActivity.kt` (`.onPreviewKeyEvent`) |
| Theme colors, `ColorScheme`, typography | `app/src/main/java/com/example/ui/theme/Color.kt`, `Theme.kt`, `Type.kt` |
| Bundled fonts | `app/src/main/res/font/orbitron.ttf`, `plus_jakarta_sans.ttf` |
| Fighter stats, palettes, specials | `app/src/main/java/com/example/model/FighterCatalog.kt` |
| Stage lighting, particles, hazards | `app/src/main/java/com/example/model/StageCatalog.kt` |
| Move frame windows, multipliers, combo trials | `app/src/main/java/com/example/model/CombatModels.kt` (`ActionType`, `CombatFrameDataCatalog`, `ComboTrialsCatalog`) |
| Combat physics, hitboxes, cancels, parry, clash | `app/src/main/java/com/example/engine/CombatEngine.kt` |
| 6-frame input buffer, input history, trial tracker | `app/src/main/java/com/example/engine/CombatInputBuffer.kt` |
| CPU AI & Training dummy presets | `app/src/main/java/com/example/engine/CombatAiBrain.kt` |
| 60 Hz simulation loop, Arcade ladder, settings actions | `app/src/main/java/com/example/viewmodel/GameViewModel.kt` |
| DataStore persistence keys & defaults | `app/src/main/java/com/example/data/PlayerPrefsRepository.kt`, `CombatModels.kt` (`GameSettings`) |
| OpenGL render passes, HDR/shadow/bloom, camera | `app/src/main/java/com/example/gl/CombatGLSurfaceView.kt`, `GlTextureThread.kt` |
| GLSL ES 300 shaders & visual styles | `app/src/main/java/com/example/gl/ShaderProgram.kt` |
| 3D fighter geometry, poses, procedural stages | `app/src/main/java/com/example/gl/FighterRenderer3D.kt`, `FighterPoseSolver.kt`, `ArenaRenderer3D.kt`, `MeshPrimitives.kt` |
| Synthesized SFX, combat music, TTS announcer | `app/src/main/java/com/example/audio/CombatAudioEngine.kt` |
| Pre-bundled artwork mapping & drawables | `app/src/main/java/com/example/ai/BundledArtCatalog.kt`, `app/src/main/res/drawable/img_*.jpg` |
| AI Scouting & Post-Match Coach prompts/models | `app/src/main/java/com/example/ai/FightCoachViewModel.kt` |
| Post-match accuracy % & `S`/`A`/`B`/`C` grading | `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt` |
| AI Art Studio prompts, models, disk save, undo | `app/src/main/java/com/example/ai/ArtStudioViewModel.kt` |
| AI Art Studio UI modal & quick-edit chips | `app/src/main/java/com/example/ui/components/ArtStudioModal.kt` |
| PNG export & Android share sheet | `app/src/main/java/com/example/ai/ArtShareHelper.kt` |
| Firebase App Check (debug/release) | `app/src/main/java/com/example/ai/AppCheckConfig.kt`, `app/src/main/res/values/firebase_applet_config.xml` |
| HUD bars, floating text, touch joystick/buttons | `app/src/main/java/com/example/ui/components/CombatMeterBars.kt`, `CombatControlsCluster.kt` |
| Launch splash, VS clash banner, portrait resolver | `app/src/main/java/com/example/ui/components/CinematicOverlays.kt` |
| Training HUD bar, input tape, combo trial card, frame data | `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt` |
| Controls reference modal | `app/src/main/java/com/example/ui/components/ControlsGuideModal.kt` |
| Offline unit & architecture boundary tests | `app/src/test/java/com/example/*.kt` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
