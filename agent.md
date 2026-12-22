# Aether Clash — Repository Guide (`agent.md`)

## 1. Project Overview

### Identity
- **App name:** Aether Clash (`app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `metadata.json`)
- **Application ID:** `com.aistudio.aetherclash.vqrkzm` (`app/build.gradle.kts`)
- **Kotlin/Android namespace:** `com.example` (`app/build.gradle.kts` — do not rename source packages when changing `applicationId`)
- **One-line description:** Native Android 3D 1v1 fighting game built with Jetpack Compose, a custom OpenGL ES 3.0 renderer, a fixed-timestep Kotlin combat engine, procedural audio, deterministic match replays, UTC daily challenges, optional Firebase Firestore cloud sync/leaderboards via Google Sign-In, and Firebase AI Logic features (coaching, matchup scouting, and image generation/editing).
- **Long description:** Aether Clash is an adaptive portrait/landscape/tablet Android fighting game (`android:screenOrientation="fullUser"`, single-player plus local 2-player Versus) featuring 10 procedural 3D fighters (each with 3 combo trials, 30 total), 13 procedural 3D arenas (3 with active physics/hazard mechanics), and 4 game modes: Arcade (dynamic 4-match ladder with boss rotation and `ruined_sector` placement), Survival (endless single-round waves with HP/meter carry-over, resumable active runs, per-fighter best streaks, and toggleable wave difficulty ramp), Versus (1v1 vs fighter-aware CPU or local 2P via split keyboard or dual gamepads), and Training (infinite timer, auto-regen, 7 dummy presets, 3-slot facing-normalized dummy record/playback with random replay, input history, 3D hitbox viewer, static on-hit/on-block frame data, and combo trials). Wave 4 adds a pure-JVM `CombatHitGeometry` extraction, centralized `AetherDimens` spacing/stroke tokens, WCAG AA contrast fixes (`TextMuted = #93A2BF`, `CrimsonText = #FF7A96`), bundled `jetbrains_mono.ttf`, `AdaptiveLayout` width classes with tablet `NavigationRail` and List-Detail panes, a Freeform Touch Layout Drag Editor (normalized `[0..1]` positions with snap grid), RLE-compressed deterministic match replays with a Replay Theater (pause, 0.5x/1x/2x speed, +1F step, round jump, hitbox toggle, max 20 local files), UTC date-seeded Daily Combo & Survival Challenges with streaks, and optional Google Sign-In cloud sync (monotonic best-value merge) and non-PII global leaderboards via Firebase Firestore (`users/{uid}` and `leaderboards/{boardType}_{uid}`). All 3D fighter geometry, animations, stages, shaders, particles, SFX WAVs, and dynamic combat music are synthesized procedurally at runtime; pre-bundled raster artwork covers all 10 fighter portraits, all 13 stage backdrops, key art, and the adaptive launcher icon.

### Problem It Solves & Target Users
- **Problem:** Delivers a self-contained, responsive 3D fighting game on Android without external game engines, bundled 3D model packs, or recorded audio assets, paired with tactical training tools, replay review, daily challenges, customizable freeform controls, optional cloud sync/leaderboards, and automated AI coaching/art customization.
- **Target users:** Mobile fighting-game players (casual and mechanically oriented), local 2-player couch/desktop players using gamepads or split keyboard, and emulator/Chromebook/tablet players.

### Current Stage
- **MVP / advanced prototype (Wave 4 Complete).** Core combat, 3D rendering, audio, local persistence (selective progress reset, resumable Survival, per-fighter streaks, custom key/gamepad/touch bindings, freeform touch layout, local replay library, daily challenges), optional Google Sign-In + Firestore cloud sync/leaderboards (with verified & deployed zero-trust security rules), AI coaching/scouting, AI Art Studio (filterable 12-item poster gallery), PNG sharing, release R8 minification/resource shrinking, GitHub Actions CI, and 15 offline JVM/Robolectric test files (plus `firestore.test.js` emulator tests) are implemented (`versionCode = 1`, `versionName = "1.0"`). Full on-device `androidTest` instrumentation suites and real-time online PvP matchmaking are not implemented.

### Repo Layout at a Glance
```text
.
├── .aistudio/                # AI Studio platform workspace metadata and session artifacts
├── .build-outputs/           # Platform build output directory
├── .env.example              # Environment template (documents that no GEMINI_API_KEY is needed)
├── .github/
│   └── workflows/
│       └── android-ci.yml    # GitHub Actions CI: decode debug keystore, assembleDebug, testDebugUnitTest, lintDebug
├── .gitignore                # Root git ignore rules (excludes .env, debug.keystore, local.properties, build/)
├── agent.md                  # This repository guide for AI agents
├── app/                      # Single Android application module (:app)
│   ├── .gitignore            # Excludes app/build
│   ├── build.gradle.kts      # Module Gradle config, signing, SDK versions, R8/shrink flags, DecodeDebugKeystoreTask, deps
│   ├── google-services.json  # Provisioned Firebase project configuration (do not copy secrets)
│   ├── proguard-rules.pro    # R8 keep attributes (SourceFile, LineNumberTable, annotations/signatures) & App Check reCAPTCHA keeps
│   └── src/
│       ├── main/             # 71 Kotlin files, AndroidManifest.xml, and res/ (incl. 3 local .ttf fonts, 28 drawables & res/raw/keep.xml)
│       └── test/             # 15 offline JVM/Robolectric test files (incl. WaveFourPureJvmTest & WaveFourUiSmokeTest)
├── build.gradle.kts          # Root Gradle plugin declarations (apply false)
├── debug.keystore.base64     # Base64-encoded debug keystore decoded by Gradle/CI when absent (do not modify)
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
| KSP Plugin | `com.google.devtools.ksp` | `2.3.14` (declared in catalog; **not** applied in `build.gradle.kts` / `app/build.gradle.kts`) | `gradle/libs.versions.toml` |
| Secrets Plugin | `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` | `2.0.1` (reads `.env` / `.env.example`) | `app/build.gradle.kts` |
| Google Services Plugin | `com.google.gms.google-services` | `4.5.0` (`missingGoogleServicesStrategy = WARN`) | `app/build.gradle.kts` |

### Active Libraries (`app/build.gradle.kts`)
| Scope | Library / Artifact | Version | Purpose |
| :--- | :--- | :--- | :--- |
| `implementation` | `androidx.compose:compose-bom` | `2026.06.01` | Aligns Compose artifacts below (Compose `1.11.x`; newer BOMs require `compileSdk 37`) |
| `implementation` | `compose.ui`, `ui-graphics`, `ui-tooling-preview` | BOM | Declarative UI, `Canvas`, graphics layers |
| `implementation` | `compose.material3` | BOM | Material 3 theme and widgets |
| `implementation` | `compose.material-icons-core`, `material-icons-extended` | `1.7.8` (pinned) | Vector icons (`Icons.Filled`, `Icons.AutoMirrored`); decoupled from BOM |
| `implementation` | `androidx.activity:activity-compose` | `1.10.1` | `ComponentActivity`, `setContent`, `enableEdgeToEdge`, `BackHandler` |
| `implementation` | `androidx.core:core-ktx` | `1.18.0` | `FileProvider`, `WindowCompat`, `SharedPreferences.edit` KTX |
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
| `testImplementation` | `androidx.test:core` | `1.6.1` | `ApplicationProvider`, `ActivityScenario` |
| `testImplementation` | `androidx.test.ext:junit` | `1.3.0` | `AndroidJUnit4` runner |
| `testImplementation` | `androidx.compose.ui:ui-test-junit4` | BOM | Robolectric Compose UI smoke tests (`LaunchToFightSmokeTest.kt`, `UiFlowsSmokeTest.kt`) |
| `testImplementation` | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | `1.10.2` | Coroutine testing utilities |
| `debugImplementation` | `compose.ui-tooling`, `compose.ui-test-manifest` | BOM | Debug preview/tooling and Robolectric Compose test manifest |

### Commented-Out (Inactive) Template Dependencies
Declared in `gradle/libs.versions.toml` and commented out in `app/build.gradle.kts` (not compiled into the APK): `accompanist-permissions` (`0.37.3`), `camera-{camera2,core,lifecycle,view}` (`1.5.0`), `navigation-compose` (`2.8.9`), `room-{runtime,ktx,compiler}` (`2.7.0`), `coil-compose` (`2.7.0`), `retrofit` / `converter-moshi` (`2.12.0`), `firebase-firestore`, `firebase-auth`, `credentials` / `credentials-play-services-auth` (`1.5.0`), `googleid` (`1.1.1`), `okhttp` / `logging-interceptor` (`4.10.0`), `moshi-kotlin` / `moshi-kotlin-codegen` (`1.15.2`), `play-services-location` (`21.3.0`), and the `androidTestImplementation` entries (`compose-bom`, `ui-test-junit4`, `espresso-core` `3.7.0`, `androidx.test.ext:junit` `1.3.0`, `androidx.test:runner` `1.6.2`).

### Subsystem Summary
- **Styling approach:** Jetpack Compose Material 3 dark-only theme (`AetherClashTheme`) with custom `ColorScheme` (`Color.kt`), `CatalogColors.kt` ARGB-to-`Color` extensions, `Typography` (`Type.kt`) backed by 2 locally bundled static single-weight `.ttf` fonts (`orbitron.ttf`, `plus_jakarta_sans.ttf`), and `AetherShapes` (`Shape.kt`).
- **State management:** Three Jetpack `ViewModel` instances (`GameViewModel`, `FightCoachViewModel`, `ArtStudioViewModel`) exposing immutable `StateFlow` and `SharedFlow`, collected via `collectAsStateWithLifecycle()`.
- **Routing:** Manual enum state switch inside `AnimatedContent` (`when (currentRoute)` on `ScreenRoute`) in `MainActivity.kt` (180 ms fade-in / 140 ms fade-out for non-combat routes; instant on `COMBAT` entry/exit) with per-screen/per-modal `BackHandler` hooks (`navigation-compose` is commented out).
- **Data fetching / networking:** No custom REST/Retrofit/Ktor/WebSocket client. All network calls go through the Firebase AI Logic SDK (`Firebase.ai.generativeModel(...)`). Images are decoded natively with `BitmapFactory` (Coil is commented out).
- **Audio & haptics:** `android.media.SoundPool` (10 streams, 16 synthesized mono PCM16 22,050 Hz WAVs), `android.media.AudioTrack` (`MODE_STREAM` dynamic 4-bar synth soundtrack), `android.speech.tts.TextToSpeech` (US English announcer), and Compose `LocalHapticFeedback` (no `VIBRATE` permission required).
- **Testing, linting, formatting:** JUnit 4 + Robolectric offline unit tests (`unitTests.isIncludeAndroidResources = true`). Android Lint is available via Gradle defaults. `kotlin.code.style=official` is set in `gradle.properties`; no `ktlint`, `detekt`, `spotless`, or `.editorconfig` is configured.
- **Backend / database / third-party services:** Firebase AI Logic, Firebase App Check, Firebase Authentication (Google Sign-In via Jetpack `CredentialManager` `GetSignInWithGoogleOption`), and Firebase Cloud Firestore named database `ai-studio-android-aethercl-6abdf993-03b3-485b-b64d-2c2fa570aa4a` (`firebase-blueprint.json`, `firestore.rules`, `firebase.json`, `firestore.test.js`). Optional sign-in; full offline play without login wall. No Room, analytics, crash reporting, or ad SDKs.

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
│      ├─ Screen switch: AnimatedContent(ScreenRoute)                     │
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
- **Fixed-Timestep Simulation Loop & Isolated 60 Hz Collection:** `GameViewModel.startCombatLoop()` runs on `Dispatchers.Default` with `FIXED_STEP_NS = 16_666_667L` (60 Hz), clamped frame delta `MAX_FRAME_DELTA_NS = 50_000_000L`, and `MAX_CATCHUP_STEPS = 3`. Touch, keyboard, and gamepad threads write into two `@Volatile` `LiveInputLatch` instances (`p1Latch` and `p2Latch`, in `viewmodel/LiveInputLatch.kt`); the simulation loop drains them via `consume()` and calls `engine.step(p1Input, p2Input = if (p2Human) p2Latch.consume() else null)`. To avoid 60 Hz root recomposition, `gameVm.combatSnapshot` is collected only inside the non-inline `CombatRouteOverlay` (`MainActivity.kt`) for `CombatHudOverlay`, pushed directly to `glView` from a dedicated `LaunchedEffect(glView, gameVm)` collector, observed via `distinctUntilChanged()` for pause state, and read via `.value` inside `onPreviewKeyEvent`.
- **Pure-JVM `engine/` & `model/` Boundary:** Both `engine/` and `model/` packages import no `android.*` or `androidx.*` packages. `CombatEngine` communicates outward strictly through callbacks (`onSfx`, `onAnnounce`, `onSpark`, `onVfx`) and returns `CombatSnapshot`, while `FighterCatalog.kt` and `StageCatalog.kt` store raw opaque ARGB `Long` tokens (`accentColorArgb` / `badgeColorArgb`) mapped to Compose `Color` in `ui/theme/CatalogColors.kt`. This boundary is enforced across all `engine/` and `model/` files by `CombatArchitectureBoundaryTest.kt`.
- **Decoupled `TextureView` EGL Thread:** `CombatGLSurfaceView` subclasses `android.view.TextureView` (not `GLSurfaceView`) to avoid `SurfaceSyncGroup` synchronization stalls under Compose overlays. It starts inactive (`isRenderActive = false`) and delegates EGL lifecycle and rendering to `GlTextureThread` (`"AetherGLThread"`, `renderActive = false`, `INITIAL_STARTUP_YIELD_MS = 120L`), sharing scene state via a `@Volatile` `RenderSceneMode` and lock-free `ConcurrentLinkedQueue` VFX/spark queues.
- **Deferred Viewport Mount & Render Pausing Under Opaque Overlays:** `MainActivity.kt` defers hidden `AnimatedContent` composition by one frame (`menuContentReady` via `withFrameNanos`) while `LaunchSplashOverlay` covers the screen, and mounts `PersistentGlViewport` (wrapping `CombatGLSurfaceView`) only after the splash ends and 3D is first needed (`pendingVsClash != null || route != ScreenRoute.MAIN_MENU || !settings.menuCinematicBackdrop`), keeping it mounted afterward so shaders stay warm. Continuous GL rendering is paused via `glView.setRenderActive(false)` when `ArtStudioModal`, `LaunchSplashOverlay`, `POST_MATCH`, `SETTINGS`, or the `MAIN_MENU` cinematic backdrop (without `pendingVsClash`) is active.
- **Manual Constructor Injection / No DI Framework:** ViewModels instantiate their dependencies directly (`CombatAudioEngine`, `PlayerPrefsRepository`, `CombatEngine`, `Firebase.ai`) and are created via Compose `viewModel()`.
- **Strict Transient-Only AI Fallback:** Both `FightCoachViewModel` and `ArtStudioViewModel` share `isTransientAiFailure` / `isTransientServerMessage` in `app/src/main/java/com/example/ai/AiFailureClassifier.kt` (with `isTransientArtFailure` preserved in `ArtStudioViewModel`). Fallback to a secondary Gemini model triggers only on timeouts (`TimeoutCancellationException` / `RequestTimeoutException`), `QuotaExceededException`, or `ServerException` matching HTTP `429`/`503`/`504` or overload phrases—never on App Check failures or `400`/`401`/`403`/`404` (`treatNotFoundAsNonTransient = true` by default). Pre-bundled art in `BundledArtCatalog` is never substituted as a fallback for failed generation requests.

### Layer Responsibilities
- **Entry points:**
  - App manifest & launcher activity: `app/src/main/AndroidManifest.xml` -> `com.example.MainActivity` (also overrides `dispatchKeyEvent` / `dispatchGenericMotionEvent` to route hardware gamepads to `GamepadInputRouter` during active combat)
  - App Check bootstrap: `configureAppCheck(this, intent)` in `MainActivity.onCreate()` (runs before `setContent`)
  - Root composable & router: `AetherClashRoot()` in `app/src/main/java/com/example/MainActivity.kt`
  - File sharing provider: `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`) configured via `app/src/main/res/xml/file_paths.xml`
- **Business logic / simulation:** `app/src/main/java/com/example/engine/` (`CombatEngine.kt`, `CombatInputBuffer.kt`, `CombatAiBrain.kt`, `TrainingRecorder.kt`), plus deterministic post-match grading helpers (`computeMatchAccuracyPercent`, `computeMatchGrade`) in `PostMatchScreen.kt`, shared `AiFailureClassifier.kt`, and prompt/filename/hex/sampling helpers in `ArtStudioViewModel.kt`.
- **State orchestration & input routing:** `app/src/main/java/com/example/viewmodel/` (`GameViewModel.kt`, `LiveInputLatch.kt`, `GamepadInputRouter.kt`, `CombatKeyboardController.kt`), `app/src/main/java/com/example/ai/FightCoachViewModel.kt`, `app/src/main/java/com/example/ai/ArtStudioViewModel.kt`.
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
| 4.7 | Game Modes (Arcade, Survival, Versus, Training) | `viewmodel/GameViewModel.kt`, `ui/screens/` | ✅ Working |
| 4.8 | Combo Trials, Training Recorder & Frame Data Sheet | `model/CombatModels.kt`, `engine/TrainingRecorder.kt`, `ui/components/TrainingHudPanels.kt` | ✅ Working |
| 4.9 | 6-Pass OpenGL ES 3.0 Renderer & Visual Styles | `gl/CombatGLSurfaceView.kt`, `gl/ShaderProgram.kt`, `gl/GlTextureThread.kt` | ✅ Working |
| 4.10 | Cinematic Overlays, Key Art & Launcher Icon | `ui/components/CinematicOverlays.kt`, `ai/BundledArtCatalog.kt` | ✅ Working |
| 4.11 | Procedural Audio, Dynamic Music & TTS Announcer | `audio/CombatAudioEngine.kt` | ✅ Working |
| 4.12 | Touch Controls, Haptics, Split Keyboard & Gamepads | `ui/components/CombatControlsCluster.kt`, `viewmodel/CombatKeyboardController.kt`, `viewmodel/GamepadInputRouter.kt` | ✅ Working |
| 4.13 | Pre-Match AI Scouting Briefing (Rematch-Aware) | `ai/FightCoachViewModel.kt`, `ui/components/ScoutingModalCard.kt` | ✅ Working |
| 4.14 | Post-Match Grading & AI Fight Coach | `ai/FightCoachViewModel.kt`, `ui/screens/PostMatchScreen.kt` | ✅ Working |
| 4.15 | AI Art Studio & Victory Poster Gallery | `ai/ArtStudioViewModel.kt`, `ui/components/ArtStudioModal.kt`, `ui/components/PosterGalleryStrip.kt` | ✅ Working |
| 4.16 | Zero-Permission Artwork Sharing | `ai/ArtShareHelper.kt`, `res/xml/file_paths.xml` | ✅ Working |
| 4.17 | Controls Guide, Settings, Reset & Local Persistence | `ui/components/ControlsGuideModal.kt`, `ui/components/ResetProgressDialog.kt`, `ui/screens/SettingsScreen.kt`, `data/PlayerPrefsRepository.kt` | ✅ Working |
| 4.18 | Freeform Touch Layout Drag Editor | `model/TouchLayoutModels.kt`, `ui/components/TouchLayoutEditorOverlay.kt`, `ui/components/CombatControlsCluster.kt` | ✅ Working |
| 4.19 | Deterministic Match Replays & Replay Theater | `engine/MatchReplay.kt`, `data/MatchReplayRepository.kt`, `ui/screens/ReplayTheaterScreen.kt`, `ui/components/ReplayPlaybackBar.kt` | ✅ Working |
| 4.20 | UTC Daily Combo & Survival Challenges | `model/DailyChallenge.kt`, `ui/components/DailyChallengeCard.kt` | ✅ Working |
| 4.21 | Optional Cloud Sync & Leaderboards (Firestore) | `model/CloudModels.kt`, `cloud/CloudSyncRepository.kt`, `cloud/GoogleAuthHelper.kt`, `viewmodel/CloudSyncViewModel.kt`, `ui/screens/CloudHubScreen.kt`, `firestore.rules` | ✅ Working |
| 4.22 | Adaptive Portrait/Tablet Layouts & Fonts/Contrast | `ui/components/AdaptiveLayout.kt`, `ui/theme/Dimens.kt`, `ui/theme/Color.kt`, `ui/theme/Type.kt`, `res/font/` | ✅ Working |

### 4.1 Core 1v1 Combat Engine
- **Summary:** Fixed 60 Hz deterministic-step 3D-lane fighting simulation (best-of-3 rounds by default or configurable `roundsToWin`, 99-second timer, `arenaHalfWidth = 6.6f`, `arenaHalfDepth = 1.85f`).
- **User-facing behavior:** Walk, run, jump, crouch, 3-hit light chain (`LIGHT_1` -> `LIGHT_2` -> `LIGHT_3`), `LOW_SWEEP` (Down+Light/Heavy), `HEAVY`, `ANTI_AIR_LAUNCHER` (Up+Special), aerial attacks (`AIR_LIGHT`, `AIR_HEAVY`, once-per-jump `AIR_SPECIAL`), `SPECIAL`, `EX_SPECIAL`, `GRAB` (guard-breaking side swap; simultaneous grabs trigger throw tech), and `ULTIMATE`. Supports hitstop, KO slow-motion, counter-hits, wall bounces, projectile clashes (equal-tier beams cancel; EX pierces standard shots), special/EX cancels on hit/block, jump-cancel on `LIGHT_2` and `ANTI_AIR_LAUNCHER`, and "PERFECT" round announcements. Accepts `isP2Human` (restricted to `GameMode.VERSUS`), `roundsToWin`, `p1StartingHealth`, and `p1StartingMeter` on `startMatch`, and optional `p2Input: PlayerInputState?` on `step`.
- **Files / components involved:** `app/src/main/java/com/example/engine/CombatEngine.kt`, `app/src/main/java/com/example/model/CombatModels.kt`, `app/src/main/java/com/example/viewmodel/GameViewModel.kt`.
- **Data / APIs it depends on:** `FighterSpec`, `StageSpec`, `PlayerInputState`, `ActionType`, `CombatFrameDataCatalog`, `CombatSnapshot`, `MatchTelemetry`.
- **Edge cases and current limitations:** Single `CombatEngine` instance per `GameViewModel`; P2 uses its own 6-frame `CombatInputBuffer` (`p2Buffer`) when `isP2Human` is true (forced `false` outside `VERSUS`). `CombatEngine.kt` is 2,173 lines in one file.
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
- **Edge cases and current limitations:** All 10 fighters ship with pre-bundled raster portrait drawables (overrideable in AI Art Studio, with procedural `Canvas` `FighterPortraitEmblem` as fallback for unknown IDs).
- **Status:** ✅ Working

### 4.5 13-Stage Catalog & Environment Hazards
- **Summary:** Thirteen themed 3D stages with distinct skies, lighting, floor reflectivity/roughness, ambient particles, and optional physics/hazards.
- **User-facing behavior:** Pick any of 13 stages on `StageSelectScreen` (or tap Random): `neon_rooftop` (0), `fight_club` (1), `ancient_temple` (2), `cyber_street` (3), `desert_ruins` (4), `arctic_base` (5), `volcanic_forge` (6 — `EDGE_HEAT`, 18 DMG/s), `sky_dojo` (7), `industrial_factory` (8), `jungle_shrine` (9), `space_station` (10 — `LOW_GRAVITY`, `-0.019`), `final_throne` (11 — `LOW_GRAVITY`, `-0.021`), and `ruined_sector` (12 — featured stage, displayed full-width at top). Hazards can be toggled globally in Settings (`stageHazardsEnabled`).
- **Files / components involved:** `app/src/main/java/com/example/model/StageCatalog.kt`, `app/src/main/java/com/example/gl/ArenaRenderer3D.kt`, `app/src/main/java/com/example/ui/screens/StageSelectScreen.kt`.
- **Data / APIs it depends on:** `StageSpec`, `StageMechanic`, `StageThemeType`, `AmbientParticleType`, `EnvironmentHazardType`.
- **Edge cases and current limitations:** All 13 stages ship with pre-bundled backdrop images (overrideable in AI Art Studio). 10 of 13 stages use `EnvironmentHazardType.NONE`.
- **Status:** ✅ Working

### 4.6 CPU AI, Fighter Profiles & Training Dummy Presets
- **Summary:** Rule-based reactive CPU opponent scaled by 3 difficulties and fighter-specific `AiFighterProfile` archetypes, plus `SurvivalDifficultyScaler` and 7 deterministic Training dummy modes.
- **User-facing behavior:** CPU scales reaction cooldown (18f Easy, 10f Normal, 5f Hard) and reaction/block/punish probabilities, modulated by `AiFighterProfile.forStyle(p2.fighter.specialStyle)` across all 10 `SpecialStyle` entries (distinct grappler, zoner, rushdown, mix-up, brawler, footsies, artillery, striker, and juggernaut tendencies). Clears one-shot button triggers during cooldown ticks. In Survival, `SurvivalDifficultyScaler.resolve(baseDifficulty, wave, autoRampEnabled)` optionally ramps difficulty (`EASY` -> `NORMAL` W3, `HARD` W6; `NORMAL` -> `HARD` W4; `HARD` stays `HARD`) without overwriting the user's persisted base setting. In Training mode, users switch the dummy between `STAND`, `AUTO_BLOCK`, `CROUCH_BLOCK`, `RANDOM_BLOCK`, `JUMP`, `WAKEUP_SWEEP`, and `COUNTER_ATTACK`.
- **Files / components involved:** `app/src/main/java/com/example/engine/CombatAiBrain.kt`, `app/src/main/java/com/example/engine/AiFighterProfile.kt`, `app/src/main/java/com/example/model/CombatModels.kt`.
- **Data / APIs it depends on:** `Difficulty`, `SpecialStyle`, `TrainingDummyPreset`, `FighterState`, `ProjectileState`, injectable `kotlin.random.Random`.
- **Edge cases and current limitations:** Still rule-based rather than adaptive/ML.
- **Status:** ✅ Working

### 4.7 Game Modes (Arcade, Survival, Versus, Training)
- **Summary:** Four playable modes plus a Featured Clash quick-launch button (`seraph` vs `titan` on `ruined_sector` in Versus).
- **User-facing behavior:**
  - **Arcade:** Dynamic 4-match championship ladder (`buildArcadeLadder`, `ARCADE_LADDER_SIZE = 4`) pairing 3 shuffled non-P1/non-boss challengers (including `seraph` and `titan`) with 1 boss from `ARCADE_BOSS_POOL = listOf("titan", "drax", "nyx")` (excluding P1) across 4 distinct stages with `ruined_sector` placed at Stage 3 or 4. Persists `opponentIds` and `stageIds` alongside `stageIndex`, `winStreak`, `score`, `bestScore`, `championCleared`, and `fighterId` so resuming reproduces the exact rolled ladder.
  - **Survival:** Endless single-round waves (`roundsToWin = 1`). Between wins, P1 keeps remaining HP plus `30%` of `maxHealth` (`SURVIVAL_HEAL_FRACTION = 0.30f`, capped at `100%`) and `25%` of `ultimateMeter` (`SURVIVAL_METER_CARRY_FRACTION = 0.25f`). Persists active mid-run state (`activeFighterId`, `activeWave`, `activeHealthFraction`, `activeMeter`, `seenOpponentIds`, `seenStageIds`) for *Continue Survival* on `MainMenuScreen`, plus per-fighter best streaks (`S<n>W` badges on `CharacterSelectScreen`). `continueSurvivalRun()` preserves any pending VS-banner matchup prepared for the resumed fighter. Supports toggleable `survivalDifficultyRamp` with wave+tier HUD label and VS banner `TIER UP` badge.
  - **Versus:** 1v1 duel with a `VS CPU` / `VS P2` toggle on Character Select (forced `false` outside Versus). Hides AI difficulty when `VS P2` is selected, displays `P1 WINS`/`P2 WINS` post-match, and skips mutating solo `FighterRecord` and `HeadToHeadRecord` stats.
  - **Training:** Infinite timer, auto-regen, lethal-health clamping (match never ends), 7 dummy presets, 3-slot facing-normalized dummy record/playback (`1`/`2`/`3` slot chips with filled dot indicator, `REC`/`PLAY`/`RND` toggle chips or `F1`/`F2`, 300-frame / 5 s cap per slot), hitbox toggle, live frame-advantage/damage/combo-damage readout, input history tape, combo trials, quick-reset (`Tab`), and inline Frame Data sheet.
- **Files / components involved:** `app/src/main/java/com/example/viewmodel/GameViewModel.kt`, `app/src/main/java/com/example/engine/TrainingRecorder.kt`, `app/src/main/java/com/example/engine/AiFighterProfile.kt`, `app/src/main/java/com/example/ui/screens/MainMenuScreen.kt`, `CharacterSelectScreen.kt`, `StageSelectScreen.kt`, `CombatHudOverlay.kt`, `PostMatchScreen.kt`.
- **Data / APIs it depends on:** `GameMode`, `ArcadeProgress`, `SurvivalProgress`, `HeadToHeadRecord`, `PlayerPrefsRepository`.
- **Edge cases and current limitations:** Online multiplayer is not implemented. Local 2P requires a hardware keyboard (split layout) or one/two hardware gamepads (on-screen touch controls drive P1 only).
- **Status:** ✅ Working

### 4.8 Combo Trials, 3-Slot Training Recorder & Frame Data Sheet
- **Summary:** 30 character-specific combo trials (3 per fighter), a 3-slot 300-frame facing-normalized dummy recorder with random replay, and a 17-entry 60 fps frame data drawer with static on-hit/on-block advantage and cancel chips.
- **User-facing behavior:** In Training, `TrainingComboTrialCard` highlights completed and next required hits, displays `CLEARED!` / `MASTERED` badges, and cycles through the fighter's 3 trials. `TrainingHudBar` includes `1`/`2`/`3` slot chips (showing filled dots when populated), `REC`, `PLAY`, and `RND` (random loop across populated slots) backed by `TrainingRecorder` (`SLOT_COUNT = 3`, injectable `Random`); switching slots, resetting positions (`Tab`), or switching dummy presets stops active recording/playback without erasing recorded slots. `FrameDataSideSheet` slides in from the right on Character Select, Training HUD, or Combat pause menu, displaying scaled startup/active/recovery bars, frame numbers, damage, stamina cost, static 1st-active-frame `HIT` and `BLK` advantage chips, cancel tags, and notes.
- **Files / components involved:** `app/src/main/java/com/example/model/CombatModels.kt`, `app/src/main/java/com/example/engine/CombatInputBuffer.kt`, `app/src/main/java/com/example/engine/TrainingRecorder.kt`, `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt`.
- **Data / APIs it depends on:** `clearedComboTrials` (`Set<String>` in `PlayerPrefsRepository`), `TrainingRecorderMode`.
- **Edge cases and current limitations:** `ComboTrialsCatalog.trialsFor` maps 9 fighters explicitly and serves `nyx` via the `else` branch. Recorded slots are in-memory only (cleared when leaving or restarting Training).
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
  - Adaptive launcher icon: `ic_launcher.xml` / `ic_launcher_round.xml` combine solid `@color/obsidian_void` (`#07090F`) background with centered `66dp` `img_launcher_clash_1797428220149.jpg`, plus a single-color `<monochrome>` vector (`ic_launcher_monochrome.xml`) for Android 13+ themed icons.
- **Files / components involved:** `app/src/main/java/com/example/ui/components/CinematicOverlays.kt`, `app/src/main/java/com/example/ai/BundledArtCatalog.kt`, `app/src/main/res/drawable/img_*`, `app/src/main/res/drawable/ic_launcher_monochrome.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`.
- **Data / APIs it depends on:** `BundledArtCatalog`, `ArtStudioViewModel.customKeyArt` / `fighterPortraits` / `stageArt`.
- **Edge cases and current limitations:** Bundled artwork JPEGs are only provided for `seraph`, `titan`, `ruined_sector`, hero key art, and launcher icon.
- **Status:** ✅ Working

### 4.11 Procedural Audio, Dynamic Music & TTS Announcer
- **Summary:** Zero-asset synthesized SFX bank, adaptive 120 BPM 4-bar combat music loop, and Android TTS voice announcer.
- **User-facing behavior:** Synthesizes 16 `SfxType` mono PCM16 22,050 Hz WAVs (`UI_CLICK`, `WHOOSH_LIGHT`, `WHOOSH_HEAVY`, `HIT_LIGHT`, `HIT_HEAVY`, `BLOCK`, `PERFECT_BLOCK`, `SPECIAL`, `EX_BURST`, `COUNTER_HIT`, `SIDESTEP`, `CLASH`, `ULTIMATE`, `KO_BOOM`, `VICTORY_STING`, `DEFEAT_STING`) into `cacheDir/sfx_bank/` with randomized pitch (`0.94f..1.06f`) on impact/whoosh/block/sidestep SFX. Streams an Am–F–G–E7-style bass/arp/kick/hat/snare track whose harmonics, hi-hat, and snare scale with `musicIntensity` (driven by round number, low HP `< 35%`, combos `>= 3`, or ultimate readiness/cut-in). Speaks round/K.O. callouts via `TextToSpeech` (`Locale.US`, pitch `0.86f`, rate `1.06f`).
- **Files / components involved:** `app/src/main/java/com/example/audio/CombatAudioEngine.kt`, `app/src/main/java/com/example/viewmodel/GameViewModel.kt`.
- **Data / APIs it depends on:** `SoundPool`, `AudioTrack`, `AudioAttributes`, `TextToSpeech`, `GameSettings` (`sfxVolume`, `musicVolume`, `announcerEnabled`).
- **Edge cases and current limitations:** `SoundPool` construction and WAV synthesis run off the main thread on `Dispatchers.IO` (`@Volatile soundPool` with `released` guard). TTS init is delayed 1200 ms on `Dispatchers.Main` (past the initial 1000 ms `SurfaceSyncGroup` window) and silently skipped if unavailable. `SoundPool.OnLoadCompleteListener` tracks decoded sample IDs in `readySoundIds` so `playSfx` skips unloaded samples safely on cold start. `musicVolume` is backed by `musicVolumeFlow` (`MutableStateFlow`): `AudioTrack` starts lazily on first audible buffer, and when muted (`<= 0.01f`) it pauses, flushes, and suspends on `musicVolumeFlow.first { it > 0.01f }` instead of polling; `stop()` is guarded by `playState` and `CancellationException` is rethrown.
- **Status:** ✅ Working

### 4.12 Touch Controls, Haptics, Custom Remapping, Split Keyboard & Gamepads
- **Summary:** Customizable on-screen virtual joystick/action cluster with ergonomic presets & edge inset, player-remappable P1/P2 keyboard and gamepad bindings (with swap-on-conflict), haptics, and menu gamepad focus rings.
- **User-facing behavior:** `VirtualJoystick` (`136.dp`) and `CombatActionCluster` scale by both `hudScale` (`0.8..1.2`) and `TouchLayoutPreset` (`DEFAULT`, `COMPACT_INNER`, `WIDE_TABLET`) plus configurable horizontal `touchEdgeInsetDp` (`0f..56f`). `ControlRemapSection` in `SettingsScreen` provides preset chips, edge-inset slider, `P1 KEY` / `P2 KEY` / `PAD` tabs for all 11 `BindableAction`s (`LIGHT`, `HEAVY`, `SPECIAL`, `EX_SPECIAL`, `GRAB`, `BLOCK`, `DODGE`, `BURST`, `ULTIMATE`, `SIDESTEP_IN`, `SIDESTEP_OUT`), interactive key/button capture `AlertDialog` with automatic swap feedback (`rebindWithSwap`), and per-profile reset. `CombatKeyboardController` and `GamepadInputRouter` route custom bindings while preserving directional movement, `Start`/`Esc` pause, `Tab`/`F1`/`F2` Training shortcuts, and LB+RB Burst chord. Menu cards/chips apply `Modifier.menuFocusableCard` for visible keyboard/gamepad focus rings.
- **Files / components involved:** `app/src/main/java/com/example/model/ControlBindings.kt`, `app/src/main/java/com/example/ui/components/ControlRemapSection.kt`, `app/src/main/java/com/example/ui/components/MenuFocusModifier.kt`, `app/src/main/java/com/example/ui/components/CombatControlsCluster.kt`, `app/src/main/java/com/example/ui/screens/CombatHudOverlay.kt`, `app/src/main/java/com/example/viewmodel/CombatKeyboardController.kt`, `app/src/main/java/com/example/viewmodel/GamepadInputRouter.kt`, `app/src/main/java/com/example/MainActivity.kt`.
- **Data / APIs it depends on:** `ControlBindings`, `TouchLayoutPreset`, `BindableAction`, `BindingProfile`, `LocalHapticFeedback`, `pointerInput`, `onPreviewKeyEvent`, `FocusRequester`, `dispatchKeyEvent`, `dispatchGenericMotionEvent`, `GameSettings`.
- **Edge cases and current limitations:** Freeform per-button drag positioning is not implemented (ergonomic presets + edge inset slider are used instead).
- **Status:** ✅ Working

### 4.13 Pre-Match AI Scouting Briefing (Rematch-Aware)
- **Summary:** On-demand streaming 3-bullet tactical matchup briefing accessible from Character Select and Stage Select, enriched with career and head-to-head records.
- **User-facing behavior:** Tapping `SCOUT` opens `ScoutingModalCard`, streaming a 3-bullet gameplan covering neutral/spacing, countering P2's signature special, and leveraging the selected stage's mechanic. Includes `p1Record` career `W-L` and `HeadToHeadRecord` `<p1>_vs_<p2>` `W-L` (plus trailing/leading/tied trend guidance) in `buildScoutingPrompt`, and deduplicates requests via `buildScoutKey` (including career and H2H counts). Supports retry on error/timeout.
- **Files / components involved:** `app/src/main/java/com/example/ai/FightCoachViewModel.kt` (`scoutMatchup`, `buildScoutKey`, `buildScoutingPrompt`, `ScoutingUiState`), `app/src/main/java/com/example/ui/components/ScoutingModalCard.kt`, `app/src/main/java/com/example/ui/screens/CharacterSelectScreen.kt`, `app/src/main/java/com/example/ui/screens/StageSelectScreen.kt`.
- **Data / APIs it depends on:** `Firebase.ai` (`gemini-4-carbon` high thinking, 35 s timeout -> `gemini-3.5-flash-lite` minimal thinking, 25 s timeout), `INTERNET`, App Check, `FighterRecord`, `HeadToHeadRecord`.
- **Edge cases and current limitations:** Requires network connectivity and valid App Check attestation; returns error state offline. Not persisted across sessions.
- **Status:** ✅ Working

### 4.14 Post-Match Grading & AI Fight Coach
- **Summary:** Deterministic `S`/`A`/`B`/`C` match grading, telemetry summary, automatic streaming AI analysis, rematch habit comparison, and follow-up chat with 5 quick prompts.
- **User-facing behavior:** After `MATCH_OVER` (85-frame delay), `PostMatchScreen` displays winner/loser outcome (`P1 WINS`/`P2 WINS` for local 2P, `WAVE CLEARED`/`RUN ENDED` + carry-over banner for Survival, Arcade Champion banner on stage 3 clear), fighter portraits, stats, accuracy %, and grade (`computeMatchGrade`: base 55 win / 20 loss + round diff + max combo + parries + counter-hits + accuracy; `S` requires win and `>= 90`). Automatically calls `FightCoachViewModel.analyzeMatch(telemetry)` (labeling local 2P matches). On rematch (`prepareForRematch()`), preserves `priorMatchTelemetry` so the coach compares habit changes. Users can ask follow-up questions in chat using 5 preset quick-prompt pills (including `Guard & defense` and `Sweep / anti-air`) or custom input (clamped to `MAX_FOLLOW_UP_PAIRS = 6`).
- **Files / components involved:** `app/src/main/java/com/example/ai/FightCoachViewModel.kt`, `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt`.
- **Data / APIs it depends on:** `MatchTelemetry`, `CoachUiState`, `CoachMessage`, `Firebase.ai` (`gemini-4-carbon` -> `gemini-3.5-flash-lite`).
- **Edge cases and current limitations:** `buildCoachMatchKey` (`FightCoachViewModel.kt`) includes `p1FighterId`, `p2FighterId`, `stageId`, `p1Won`, `totalMatchSeconds`, `p1DamageDealt`, and `p1WhiffedAttacks`. Each attempt inside `runWithFallback` resets `_scoutingState` / `_uiState` to `Loading` before streaming, clearing stale partial primary text on fallback. Coaching history is in-memory only and not persisted across app restarts.
- **Status:** ✅ Working

### 4.15 AI Art Studio & Victory Poster Gallery
- **Summary:** In-app modal for generating, conversationally editing, undoing, inspecting, equipping, deleting, and reverting custom artwork across 4 modes, including a 12-item Victory Poster gallery.
- **User-facing behavior:** Opened from Main Menu (`KEY_ART` with pre-populated `FEATURED_ANDROID_CLASH_PROMPT` and `UE5_CINEMATIC`), Character Select (`FIGHTER_PORTRAIT`, 1:1), Stage Select (`ARENA_CONCEPT`, 16:9), or Post-Match (`VICTORY_POSTER`, 16:9 stamped with exact match stats and grade). Offers 6 `ArtStylePreset` options, freeform prompt/twist input, mode-specific quick-edit chips, image-to-image `EDIT IMAGE` with 2-step undo stack (`MAX_UNDO_DEPTH = 2`), generation cancellation, and `SAVE`/`REVERT` controls. `VICTORY_POSTER` mode stays accessible whenever `telemetry != null || totalPosterCount > 0 || savedPosters.isNotEmpty()`, writes JSON sidecar metadata (`poster_<timestampMs>.json` via `org.json.JSONObject` storing `matchupLabel`, `p1Id`, `p2Id`, `mode`, `grade`, `savedAtMs`), deletes/prunes sidecars alongside PNGs (`MAX_SAVED_POSTERS = 12`), and gracefully falls back for legacy posters without sidecars. `PosterGalleryStrip` adds horizontal `PosterFilter` chips (`ALL`, `S_RANK`, `ARCADE`, `SURVIVAL`, `VERSUS`), grade badges, and matchup captions.
- **Files / components involved:** `app/src/main/java/com/example/ai/ArtStudioViewModel.kt`, `app/src/main/java/com/example/ai/AiFailureClassifier.kt`, `app/src/main/java/com/example/ui/components/ArtStudioModal.kt`, `app/src/main/java/com/example/ui/components/ArtStudioPreviewStates.kt`, `app/src/main/java/com/example/ui/components/PosterGalleryStrip.kt`, `app/src/main/java/com/example/ai/BundledArtCatalog.kt`.
- **Data / APIs it depends on:** `Firebase.ai` (`gemini-nano-banana-3` -> `gemini-nano-banana-2.1`, 60 s timeout each), `ResponseModality.IMAGE`, `ImageConfig` (`LANDSCAPE_16x9`, `SIZE_1K` for wide modes; omitted for 1:1), `BitmapFactory`, `org.json.JSONObject`, `filesDir/ai_art/`.
- **Edge cases and current limitations:** Image generation requires Firebase Blaze billing/quota; error messages append a Blaze hint when billing/quota keywords appear. `artFileName(ArtMode.VICTORY_POSTER, rawId)` remains `"poster_last.png"` for backwards compatibility.
- **Status:** ✅ Working

### 4.16 Zero-Permission Artwork Sharing
- **Summary:** Exports the currently viewed Art Studio bitmap to a temporary PNG and invokes Android's native share chooser via `FileProvider`.
- **User-facing behavior:** Tapping Share in `ArtStudioModal` compresses the active `ArtGenUiState.Success` bitmap to PNG inside `cacheDir/shared_art/aether_clash_<mode>_<sanitizedId>.png`, prunes the cache to the 8 most recent files (`MAX_CACHED_SHARES = 8`), and launches `Intent.createChooser(ACTION_SEND)` with `FLAG_GRANT_READ_URI_PERMISSION`. Displays a status banner if export or chooser launch fails.
- **Files / components involved:** `app/src/main/java/com/example/ai/ArtShareHelper.kt`, `app/src/main/java/com/example/ai/ArtStudioViewModel.kt` (`shareCurrentArt`), `app/src/main/res/xml/file_paths.xml`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/MainActivity.kt`.
- **Data / APIs it depends on:** `androidx.core.content.FileProvider`, `ClipData.newRawUri`, `Intent.ACTION_SEND`, `cacheDir/shared_art/`. No storage permissions required.
- **Edge cases and current limitations:** Shares whichever image is currently loaded in `ArtGenUiState.Success` (including unedited bundled presets or unsaved generations). Note: PNG is lossless, so the quality parameter `95` passed to `Bitmap.compress(PNG, 95, out)` is ignored by Android.
- **Status:** ✅ Working

### 4.17 Controls Guide, Settings, Reset & Local Persistence
- **Summary:** Reference modal for touch/keyboard/gamepad/training mechanics and a responsive settings screen backed by Jetpack DataStore Preferences with selective progress reset.
- **User-facing behavior:** `ControlsGuideModal` lists 5 sections covering movement, 3D evasion, offense/cancels, defense/meter breakers, pause/training shortcuts, and local 2P / gamepad / dummy recorder bindings. `SettingsScreen` (reachable from Main Menu or Combat pause, returning to `settingsReturnRoute`) configures difficulty, 3D render resolution, 3D visual style, stage hazards, training hitboxes, menu cinematic backdrop, SFX/music volume, voice announcer, haptics, dedicated dodge button, HUD scale (`80%–120%`), HUD opacity (`50%–100%`), `RESET DEFAULTS`, and a separate `RESET PROGRESS` button opening `ResetProgressDialog` (3 checkboxes: Fighter Records & Matchups, Arcade & Survival Progress, Cleared Combo Trials; confirm disabled when none selected; inline confirmation banner).
- **Files / components involved:** `app/src/main/java/com/example/ui/components/ControlsGuideModal.kt`, `app/src/main/java/com/example/ui/components/ResetProgressDialog.kt`, `app/src/main/java/com/example/ui/screens/SettingsScreen.kt`, `app/src/main/java/com/example/data/PlayerPrefsRepository.kt`, `app/src/main/java/com/example/viewmodel/GameViewModel.kt`.
- **Data / APIs it depends on:** `androidx.datastore.preferences` (`aether_clash_prefs`), `GameSettings`, `FighterRecord`, `HeadToHeadRecord`, `ArcadeProgress`, `SurvivalProgress`.
- **Edge cases and current limitations:** All 4 sliders (`sfxVolume`, `musicVolume`, `hudScale`, `hudOpacity`) apply clamped in-memory updates during drag and flush to DataStore via `GameViewModel.persistSettings()` on `onValueChangeFinished` (and on `closeSettings()`), preserving in-flight slider values across concurrent DataStore emissions. `clearProgress` executes atomically inside a single `dataStore.edit` block without touching settings.
- **Status:** ✅ Working

---

## 5. UI / UX

### Screen-by-Screen Inventory & Routes
Routing is driven by `ScreenRoute` in `MainActivity.kt` (`AetherClashRoot`).

| Route / Overlay | Composable & File | Purpose | Back Behavior (`BackHandler`) | GL Rendering |
| :--- | :--- | :--- | :--- | :--- |
| `ScreenRoute.MAIN_MENU` | `MainMenuScreen` (`ui/screens/MainMenuScreen.kt`) | Title, career/trial summary, Featured Clash CTA, Continue Arcade (when saved mid-run), Arcade/Versus/Survival/Training mode buttons, backdrop toggle, showcase cycle, Controls, Art Studio, Settings | Closes `ControlsGuideModal` if open; otherwise default Activity back | Active only when `!menuCinematicBackdrop` or `pendingVsClash != null` |
| `ScreenRoute.CHARACTER_SELECT` | `CharacterSelectScreen` (`ui/screens/CharacterSelectScreen.kt`) | 3D fighter turntable + move preview on left; P1/CPU toggle, Swap, Random, Difficulty, featured cards + adaptive 2–4 column classic roster grid, stats, records, trial count, Frame Data, Scout, Art Studio on right | Closes `FrameDataSideSheet` or `ScoutingModalCard` if open; else `MAIN_MENU` | Active (`CharacterTurntable`) |
| `ScreenRoute.STAGE_SELECT` | `StageSelectScreen` (`ui/screens/StageSelectScreen.kt`) | Matchup chip, Random, Scout, Art Studio, Fight CTA, adaptive 2–4 column `LazyVerticalGrid` with full-span (`maxLineSpan`) featured `ruined_sector` card | Closes `ScoutingModalCard` if open; else `CHARACTER_SELECT` | Active (`MenuShowcase`) |
| `ScreenRoute.COMBAT` | `CombatRouteOverlay` (`MainActivity.kt`) -> `CombatHudOverlay` (`ui/screens/CombatHudOverlay.kt`) | Health/trailing/guard/stamina/ultimate bars with portraits, round pips, timer, pause button, combo badges, impact callouts, projected floating text, radial flash, intro legend, Training panels, touch controls, pause menu | Closes `ControlsGuideModal` -> `FrameDataSideSheet` -> calls `onTogglePause()` | Active (`LiveCombat`) |
| `ScreenRoute.POST_MATCH` | `PostMatchScreen` (`ui/screens/PostMatchScreen.kt`) | Match verdict, Arcade Champion banner, grade badge (`S`/`A`/`B`/`C`), telemetry chips, career record, Poster Studio/Rematch/Next/Practice/Fighters/Menu buttons on left (44%); streaming AI Coach + follow-up chat on right | Navigates to `MAIN_MENU` | Paused |
| `ScreenRoute.SETTINGS` | `SettingsScreen` (`ui/screens/SettingsScreen.kt`) | 2-column scrollable settings + Reset Defaults + keyboard reference footer | Returns to `settingsReturnRoute` (`MAIN_MENU` or `COMBAT`) | Paused |
| Overlay (splash) | `LaunchSplashOverlay` (`ui/components/CinematicOverlays.kt`) | 1,150 ms startup key-art splash with progress bar | Skips splash | Paused |
| Overlay (VS banner) | `VsClashBannerOverlay` (`ui/components/CinematicOverlays.kt`) | 1,100 ms pre-match matchup banner | Skips banner and calls `onComplete()` | Active (`MenuShowcase` shader warmup) |
| Overlay (modal) | `ArtStudioModal` (`ui/components/ArtStudioModal.kt`) | AI art generation, editing, undo, save, share, revert (max width `880.dp`) | Cancels active generation if loading, then closes | Paused |
| Overlay (modal) | `ControlsGuideModal` (`ui/components/ControlsGuideModal.kt`) | Scrollable 4-section combat/controls reference (`74%` W × `84%` H) | Handled by host (`MainMenuScreen` / `CombatHudOverlay`) | Host-dependent |
| Overlay (modal) | `ScoutingModalCard` (`ui/components/ScoutingModalCard.kt`) | Streaming AI pre-match scouting card (`84%` W, max `640.dp`, × `76%` H) | Handled by host (`CharacterSelectScreen` / `StageSelectScreen`) | Host-dependent |
| Overlay (drawer) | `FrameDataSideSheet` (`ui/components/TrainingHudPanels.kt`) | Right-docked frame-data list (`54%` W, `310.dp..420.dp`) | Handled by host (`CharacterSelectScreen` / `CombatHudOverlay`) | Host-dependent |

### Component Library & Design System
- **Material 3 primitives used:** `Surface`, `Button`, `OutlinedButton`, `IconButton`, `OutlinedTextField`, `Slider`, `Switch`, `CircularProgressIndicator`, `LinearProgressIndicator`, `Icon`, `Text`, `MaterialTheme`.
- **Reusable custom components (`app/src/main/java/com/example/ui/components/`):**
  - `AdaptiveLayout.kt`: `computeAdaptiveGridColumns` and `shouldStackPanes` (`availableWidthDp in 0.1f..<600f`).
  - `FighterPortraitEmblem.kt`: `FighterPortraitEmblem` (Canvas procedural vector emblem for all 10 `FighterSilhouette` values).
  - `ScoutingModalCard.kt`: `ScoutingModalCard` (width-clamped streaming AI scouting card).
  - `RosterCards.kt`: `RosterFighterCard`, `FighterSlotChip`, `StatMeter` (internal).
  - `CinematicOverlays.kt`: `FighterPortraitVisual`, `LaunchSplashOverlay`, `VsClashBannerOverlay`, `KeyArtBackdropImage` (internal).
  - `CombatMeterBars.kt`: `FighterStatusBar`, `RoundPips`, `ComboBadge`, `CombatImpactCallout`, `IntroControlLegend`, `ProjectedFloatingTextLayer`, `TimedFloatingText`.
  - `CombatControlsCluster.kt`: `VirtualJoystick`, `CombatActionCluster`.
  - `TrainingHudPanels.kt`: `TrainingHudBar` (incl. `1`/`2`/`3` slots, `REC`/`PLAY`/`RND`), `TrainingInputHistoryTape`, `TrainingComboTrialCard`, `FrameDataSideSheet`.
  - `ControlsGuideModal.kt`: `ControlsGuideModal` (5 sections incl. local 2P, gamepad, and training recorder).
  - `ResetProgressDialog.kt`: `ResetProgressDialog` (M3 `AlertDialog` with 3 progress-reset checkboxes).
  - `ControlRemapSection.kt`: `ControlRemapSection` (touch layout preset chips, edge-inset slider, `P1 KEY`/`P2 KEY`/`PAD` tabs, action remap capture dialog with swap feedback, per-profile reset).
  - `MenuFocusModifier.kt`: `Modifier.menuFocusableCard` (high-contrast keyboard/gamepad D-pad focus rings across menus and cards).
  - `PosterGalleryStrip.kt`: `PosterGalleryStrip` (`PosterFilter` chips, grade badges, matchup captions, delete control).
  - `ArtStudioModal.kt`: `ArtStudioModal`.
  - `ArtStudioPreviewStates.kt`: `ArtStudioIdlePlaceholder`, `ArtStudioLoadingShimmer`, `ArtStudioErrorCard` (internal).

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
| `EmeraldGuard` | `#00E676` | Positive frame advantage, Survival mode, saved/cleared/mastered/guard accents |
| `SkyGuard` | `#38BDF8` | Guard/shield UI in `CombatControlsCluster.kt` |
| `VioletPlasma` | `#A855F7` | AI Art Studio and Visual Style accents |
| `TextPrimary` | `#F4F7FF` | `onBackground`, `onSurface`, `onPrimaryContainer`, `onSecondary`, `onSecondaryContainer`, `onError` |
| `TextSecondary` | `#B2C0DB` | `onSurfaceVariant`, subtitles, secondary labels (brightened from `#9AA8C7` for stronger contrast) |
| `TextMuted` | `#63708F` | Defined in `Color.kt` (not mapped into `AetherDarkColorScheme`) |
| `ChromeSteel` | `#C2CCD9` | `WAR_MACHINE` hydraulic ticks in `FighterPortraitEmblem` (`ui/components/FighterPortraitEmblem.kt`) |

Note: `Color.White` and `Color.Transparent` are also used directly across composables. `ui/theme/CatalogColors.kt` exposes `FighterSpec.accentColor` and `StageSpec.badgeColor` Compose `Color` extensions over the pure-JVM `Long` ARGB fields in `model/`. `res/values/colors.xml` defines `obsidian_void` (`#FF07090F`, referenced by `themes.xml` and `ic_launcher_background.xml`) and `aether_cyan` (`#FF00E5FF`).

### Typography (`app/src/main/java/com/example/ui/theme/Type.kt`)
Two locally bundled static single-weight TrueType fonts (`sfnt = 0x00010000`, `is_variable = false`, no `FontVariation.Settings`): `app/src/main/res/font/orbitron.ttf` (`OrbitronFontFamily`) and `app/src/main/res/font/plus_jakarta_sans.ttf` (`PlusJakartaFontFamily`). Each `FontFamily` declares a single `Font(..., FontWeight.Normal)` entry so Compose's default `FontSynthesis.All` properly synthesizes `Medium`/`Bold` weights instead of masking them with duplicate `Normal` glyphs.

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

Note: Compact labels in `TrainingHudPanels.kt`, `MainMenuScreen.kt`, `CharacterSelectScreen.kt`, `ArtStudioModal.kt`, `CombatControlsCluster.kt`, and `CombatMeterBars.kt` are floored at `10.sp` (a few untouched badge overrides in `RosterCards.kt` and `StageSelectScreen.kt` remain at `8.sp`–`9.sp`).

### Spacing Scale & Shapes
- Centralized Material 3 `AetherShapes` (`ui/theme/Shape.kt`: `extraSmall = 4.dp`, `small = 8.dp`, `medium = 12.dp`, `large = 16.dp`, `extraLarge = 24.dp`) is wired into `AetherClashTheme` and adopted on new/updated Wave 1 surfaces. No centralized `Dimens.kt` exists yet, and older composables still pass inline `RoundedCornerShape(...)` values.
- **Common spacing:** `4.dp`, `6.dp`, `8.dp`, `10.dp`, `12.dp`, `14.dp`, `16.dp`, `20.dp`, `24.dp`.
- **Common corner radii:** `4.dp`–`6.dp` (badges/chips), `8.dp`–`10.dp` (buttons/sub-cards), `12.dp`–`16.dp` (main cards/modals), `CircleShape` (portraits/action buttons).
- **Border strokes:** `1.dp`–`2.dp` `BorderStroke` outlining nearly all cards and buttons.

### Layout Patterns & Responsiveness
- **Orientation lock:** `android:screenOrientation="sensorLandscape"` with `android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden"` (`AndroidManifest.xml`).
- **Edge-to-edge & insets:** `enableEdgeToEdge` with transparent dark system bars; system navigation bars are hidden with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`. Screens apply `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)`.
- **Grid & pane patterns:**
  - `MainMenuScreen`: Left control rail (`weight(1f, fill = false)`, `widthIn(max = 380.dp)`, vertically scrollable) over backdrop.
  - `CharacterSelectScreen`: Open left 3D turntable; right panel (`fillMaxWidth(0.56f)`) using `BoxWithConstraints` + vertical scroll; classic roster uses `computeAdaptiveGridColumns(panelWidth.value, 98f, 8f)` (`2..4` columns; `4` on wide landscape) with trailing `Spacer(Modifier.weight(1f))` slots for even alignment.
  - `StageSelectScreen`: `BoxWithConstraints` + `LazyVerticalGrid` using `computeAdaptiveGridColumns(maxWidth.value, 175f, 10f)` (`2..4` columns; `4` on wide landscape) with featured `ruined_sector` spanning `GridItemSpan(maxLineSpan)` (`112.dp` tall) and classic cards `96.dp` tall.
  - `PostMatchScreen`: `BoxWithConstraints` + `shouldStackPanes` — horizontal split (`0.44f` left / remaining right) at `>= 600.dp`, vertically stacked `< 600.dp`.
  - `SettingsScreen`: `BoxWithConstraints` + `shouldStackPanes` — 2-column horizontal split at `>= 600.dp`, stacked single column `< 600.dp`.
  - `ArtStudioModal`: `widthIn(max = 880.dp)` two-pane modal stacking vertically `< 600.dp` via `shouldStackPanes`.
  - `ScoutingModalCard`: `fillMaxWidth(0.84f).widthIn(max = 640.dp).fillMaxHeight(0.76f)`.
- **Responsiveness status:** Optimized for phone/tablet landscape; `CharacterSelectScreen` and `StageSelectScreen` adapt grid column counts (`2..4`) and `PostMatchScreen`, `SettingsScreen`, and `ArtStudioModal` stack vertically under `600.dp` via `shouldStackPanes`. Full portrait-mode layout switching and `NavigationRail` are not implemented.

### Accessibility Notes
- **Touch targets:** Buttons, `IconButton`s, and selectable `Surface` chips enforce `48.dp` height/size (`Modifier.size(48.dp)`, `height(48.dp)`, or `defaultMinSize(minHeight = 48.dp)` + `minimumInteractiveComponentSize()`).
- **Content descriptions & semantics:** Functional `IconButton`s and `Image`s specify `contentDescription` (decorative icons pass `null`). Custom `pointerInput` action buttons in `CombatControlsCluster.kt` expose `semantics { role = Role.Button; contentDescription = label }`. `VirtualJoystick` exposes static `semantics { contentDescription = "Movement joystick"; stateDescription = "Drag to move, flick up to jump, hold down to crouch, double tap center to dodge" }`.
- **Keyboard & gamepad navigation:** Full combat keyboard controls via `CombatKeyboardController` (`.focusRequester(focusRequester).focusable().onPreviewKeyEvent(...)`) and hardware gamepad routing via `GamepadInputRouter` (`dispatchKeyEvent` / `dispatchGenericMotionEvent`). Non-combat menu keyboard traversal relies on default Compose focus behavior (`⚠️ UNCLEAR — verify` focus order across custom `clickable` `Surface` cards).
- **Test tags:** 105 `Modifier.testTag(...)` annotations exist across `app/src/main/java/com/example/`.
- **Contrast:** High-contrast primary white/cyan/gold on `#07090F`/`#101524`. `TextSecondary` is brightened to `#B2C0DB`, top HUD status bars enforce a `0.82f` alpha floor when `hudOpacity = 0.5f` (with center announcements opaque), and Wave 1 micro-labels are floored at `10.sp` (full automated WCAG audit not yet run: `⚠️ UNCLEAR — verify`).
- **RTL:** `android:supportsRtl="true"` is declared, with `Icons.AutoMirrored` used for directional back/send/arrow icons.

### Animations & Transitions
- `AnimatedVisibility` fade-ins/fade-outs on `LaunchSplashOverlay` (exit `340 ms`), `VsClashBannerOverlay` (`180 ms` in / `220 ms` out), and `MainMenuScreen` backdrop (`420 ms` in / `360 ms` out).
- `LaunchSplashOverlay`: `Animatable` zoom (`1.0f -> 1.06f`, `1200 ms`), title fade (`380 ms`), linear progress bar (`1080 ms`).
- `VsClashBannerOverlay`: `spring` slide (`DampingRatioLowBouncy`) and VS badge scale (`0.25f -> 1f`, `DampingRatioMediumBouncy`), plus `1040 ms` linear progress bar.
- `MainMenuScreen`: `BreathingKeyArtBackdrop` continuous `rememberInfiniteTransition` zoom/drift.
- `CombatHudOverlay`: Infinite pulsing scale (`0.96f..1.07f`, `450 ms` reverse) when Ultimate is ready; `slideInHorizontally`/`slideOutHorizontally` on `FrameDataSideSheet` (also on `CharacterSelectScreen`).
- `ArtStudioModal`: Shimmer loading placeholder (`ArtStudioLoadingShimmer`).
- Top-level `ScreenRoute` transitions in `MainActivity.kt:499` use `AnimatedContent` with a crossfade (`fadeIn(tween(180)) togetherWith fadeOut(tween(140))`) between non-combat routes, while keeping `COMBAT` entry and exit instant (`EnterTransition.None togetherWith ExitTransition.None`) so the 60 Hz `CombatRouteOverlay` snapshot collector never overlaps (and `VsClashBannerOverlay` covers match startup).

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
| `accentColorArgb` | `Long` | Opaque `0xFFRRGGBB` value (mapped to Compose `Color` via `ui/theme/CatalogColors.kt`) |
| `skinRgb`, `primaryOutfitRgb`, `secondaryTrimRgb`, `energyRgb` | `FloatArray` | 3-float sRGB `[0..1]` arrays |
| `metalness`, `roughness` | `Float` | PBR shader parameters |
| `bodyScale` | `FloatArray` | `[width, height, depth]` |

**`StageSpec` & `StageMechanic` (`StageCatalog.kt`, `CombatModels.kt`)**

| Model | Field | Type | Notes |
| :--- | :--- | :--- | :--- |
| `StageSpec` | `id`, `name`, `subtitle`, `environmentDetails` | `String` | Stage metadata |
| `StageSpec` | `themeType` | `StageThemeType` | 13-value enum |
| `StageSpec` | `particleType` | `AmbientParticleType` | 13-value enum |
| `StageSpec` | `badgeColorArgb` | `Long` | Opaque `0xFFRRGGBB` value (mapped to Compose `Color` via `ui/theme/CatalogColors.kt`) |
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
| `isP2Human` | `Boolean` | `true` only during local 2P `VERSUS` |
| `trainingRecorderMode` | `TrainingRecorderMode` | `IDLE`, `RECORDING`, or `PLAYING` |
| `trainingRecordedFrames`, `trainingRecordElapsedFrames` | `Int` | Stored frame count and active playhead/elapsed count |

**`MatchTelemetry`, `ProjectileState`, `HitSparkEvent`, `CombatVfxEvent`, `PlayerInputState` (`CombatModels.kt`)**

| Model | Fields & Types |
| :--- | :--- |
| `MatchTelemetry` | `p1FighterId: String`, `p2FighterId: String`, `stageId: String`, `difficulty: Difficulty`, `gameMode: GameMode`, `p1Won: Boolean`, `p1RoundsWon: Int`, `p2RoundsWon: Int`, `p1DamageDealt: Float`, `p2DamageDealt: Float`, `p1MaxCombo: Int`, `p1LightHits: Int`, `p1HeavyHits: Int`, `p1SpecialsUsed: Int`, `p1SpecialsHit: Int`, `p1GrabsLanded: Int`, `p1UltimatesUsed: Int`, `p1BlocksSucceeded: Int`, `p1PerfectBlocks: Int`, `p1WhiffedAttacks: Int`, `totalMatchSeconds: Int`, `timeBonus: Int`, `p1CounterHits: Int`, `p1ExSpecialsUsed: Int`, `p2LightHits: Int`, `p2HeavyHits: Int`, `p2SpecialsUsed: Int`, `p2SpecialsHit: Int`, `p2BlocksSucceeded: Int`, `p2WhiffedAttacks: Int`, `isP2Human: Boolean`, `p1RemainingHealth: Float`, `p1RemainingMeter: Float` |
| `ProjectileState` | `id: Int`, `ownerIsP1: Boolean`, `x/y/z/vx/vy/vz/radius/damage: Float`, `colorRgb: FloatArray`, `isBeam/isEx/reflectedOnce: Boolean`, `lifeFrames/maxLifeFrames: Int` |
| `HitSparkEvent` | `id: Int`, `x/y/z: Float`, `colorRgb: FloatArray`, `intensity: Float`, `isBlock/isPerfectBlock: Boolean` |
| `CombatVfxEvent` | `id: Int`, `type: CombatVfxType` (`SHOCKWAVE_RING`, `DUST_PUFF`, `FLOOR_CRACK`, `FLOATING_TEXT`), `x/y/z/scale: Float`, `colorRgb: FloatArray`, `label: String` |
| `PlayerInputState` | `moveX: Float`, `jumpPressed`, `upHeld`, `crouchHeld`, `dodgeTrigger`, `blockHeld`, `lightPressed`, `heavyPressed`, `specialPressed`, `exSpecialPressed`, `grabPressed`, `ultimatePressed`, `burstPressed: Boolean`, `sidestepDir: Float` |
| `ComboTrialSpec` | `id: String`, `title: String`, `steps: List<ActionType>`, `stepLabels: List<String>` |
| `ComboTrialState` | `trial: ComboTrialSpec`, `trialIndex/totalTrials/completedSteps/clearedCount/justClearedFrames: Int` |
| `FrameDataEntry` | `title: String`, `action: ActionType`, `damageText: String`, `notes: String`, `onHitText: String`, `onBlockText: String`, `onHitAdvantage: Int?`, `onBlockAdvantage: Int?`, `cancelTags: List<String>` |

**Persisted Models (`CombatModels.kt`)**

| Model | Fields & Defaults |
| :--- | :--- |
| `GameSettings` | `difficulty = NORMAL`, `graphicsQuality = HIGH`, `visualStyle = PBR_REALISTIC`, `sfxVolume = 0.85f`, `musicVolume = 0.55f`, `announcerEnabled = true`, `dedicatedDodgeButton = false`, `hudScale = 1.0f`, `hudOpacity = 0.90f`, `stageHazardsEnabled = true`, `trainingShowHitboxes = true`, `menuCinematicBackdrop = true`, `hapticsEnabled = true`, `survivalDifficultyRamp = true`, `touchLayoutPreset = DEFAULT`, `touchEdgeInsetDp = 0f`, `controlBindings = ControlBindings()` |
| `ControlBindings` | `p1KeyOverrides: Map<BindableAction, Int>`, `p2KeyOverrides: Map<BindableAction, Int>`, `gamepadOverrides: Map<BindableAction, Int>` (`rebindWithSwap`, `resetProfile`, `serializeOverrides`, `parseOverrides`) |
| `FighterRecord` | `wins: Int = 0`, `losses: Int = 0`, `highestCombo: Int = 0` |
| `HeadToHeadRecord` | `wins: Int = 0`, `losses: Int = 0` (computed `totalMatches`) |
| `ArcadeProgress` | `stageIndex: Int = 0`, `winStreak: Int = 0`, `score: Int = 0`, `bestScore: Int = 0`, `championCleared: Boolean = false`, `fighterId: String = ""`, `opponentIds: List<String> = emptyList()`, `stageIds: List<String> = emptyList()` |
| `SurvivalProgress` | `bestStreak: Int = 0`, `bestFighterId: String = ""`, `perFighterBest: Map<String, Int> = emptyMap()`, `activeFighterId: String = ""`, `activeWave: Int = 0`, `activeHealthFraction: Float = 1f`, `activeMeter: Float = 0f`, `seenOpponentIds: List<String> = emptyList()`, `seenStageIds: List<String> = emptyList()` (computed `hasActiveRun`) |

**AI UI State Models (`FightCoachViewModel.kt`, `ArtStudioViewModel.kt`)**

- `CoachUiState`: `Idle` | `Loading` | `Streaming(text: String, messages: List<CoachMessage>)` | `Success(messages: List<CoachMessage>)` | `Error(message: String, messages: List<CoachMessage>)`
- `CoachMessage`: `isUser: Boolean`, `text: String`
- `ScoutingUiState`: `Idle` | `Loading` | `Streaming(text: String)` | `Success(text: String)` | `Error(message: String)`
- `ArtGenUiState`: `Idle` | `Loading(mode: ArtMode, targetId: String, statusLabel: String)` | `Success(bitmap: Bitmap, mode: ArtMode, targetId: String, caption: String, modelLabel: String, isSaved: Boolean, canUndo: Boolean, isBundledPreset: Boolean)` | `Error(mode: ArtMode, targetId: String, message: String)`
- `PosterFilter`: `ALL`, `S_RANK`, `ARCADE`, `SURVIVAL`, `VERSUS`
- `PosterMetadata`: `matchupLabel: String`, `p1Id: String`, `p2Id: String`, `mode: String`, `grade: String`, `savedAtMs: Long`
- `PosterGalleryItem`: `id: String`, `fileName: String`, `savedAtMs: Long`, `label: String`, `thumbnail: Bitmap`, `metadata: PosterMetadata? = null`
- `ArtStatusBanner`: `message: String`, `isWarning: Boolean = false`
- `ArtMode`: `KEY_ART` (`isWide = true`), `FIGHTER_PORTRAIT` (`false`), `ARENA_CONCEPT` (`true`), `VICTORY_POSTER` (`true`)

### Storage & Caching
| Location | Mechanism | Contents / Retention |
| :--- | :--- | :--- |
| `filesDir/datastore/aether_clash_prefs.preferences_pb` | Jetpack DataStore Preferences (`PlayerPrefsRepository`) | Settings (incl. `survival_difficulty_ramp`, `touch_layout_preset`, `touch_edge_inset_dp`, `p1_key_bindings`, `p2_key_bindings`, `gamepad_bindings`). Arcade: `arcade_*`. Survival: `survival_best_streak`, `survival_best_fighter_id`, `survival_best_<fighterId>`, `survival_active_fighter_id`, `survival_active_wave`, `survival_active_health_fraction`, `survival_active_meter`, `survival_seen_opponents`, `survival_seen_stages`. Trials: `cleared_combo_trials`. Per-fighter: `fighter_wins_<id>`, `fighter_losses_<id>`, `fighter_combo_<id>`. Head-to-head: `h2h_wins_<p1>_vs_<p2>`, `h2h_losses_<p1>_vs_<p2>`. Atomic `clearProgress(...)` wipes chosen buckets (incl. active Survival run & per-fighter bests) without altering settings. |
| `filesDir/ai_art/` | Raw PNG + JSON sidecars (`ArtStudioViewModel`) | `key_art_main.png`, `portrait_<sanitizedId>.png`, `stage_<sanitizedId>.png`, timestamped `poster_<timestampMs>.png` + `poster_<timestampMs>.json` sidecars (capped at `MAX_SAVED_POSTERS = 12` newest; delete/prune cleans both), and legacy `poster_last.png` compatibility. |
| `cacheDir/shared_art/` | Raw PNG files (`ArtShareHelper`) | `aether_clash_<mode>_<sanitizedId>.png`; pruned to 8 newest files (`MAX_CACHED_SHARES = 8`). |
| `cacheDir/sfx_bank/` | Raw WAV files (`CombatAudioEngine`) | 16 synthesized files named `v1_<sfxtype>.wav` (22,050 Hz mono PCM16); regenerated if byte length differs. |
| `SharedPreferences` (`com.google.firebase.appcheck.debug.store.<persistenceKey>`) | Debug builds only (`AppCheckConfig.kt`) | Key `com.google.firebase.appcheck.debug.DEBUG_SECRET` copied from launch intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN` via `prefs.edit(commit = true)` (synchronous commit required before installing `DebugAppCheckProviderFactory`). |
| Android Backup / Transfer | `data_extraction_rules.xml`, `backup_rules.xml` | Both API 24–30 (`backup_rules.xml`) and API 31+ (`data_extraction_rules.xml`, cloud backup and device transfer) include only `<include domain="file" path="datastore/" />`. `sharedpref` is omitted entirely (because Android backup XML has no `*` wildcard) to keep dynamic debug App Check token stores out of backups; `ai_art/` is also omitted. |

### External Service Calls (Firebase AI Logic)
No HTTP REST endpoints are defined in this repository. All remote calls use `Firebase.ai.generativeModel(...)`.

| Caller & Method | SDK Call | Primary / Fallback Model | Config & Timeout | Payload -> Response |
| :--- | :--- | :--- | :--- | :--- |
| `FightCoachViewModel.scoutMatchup` | `model.generateContentStream(prompt)` | `gemini-4-carbon` / `gemini-3.5-flash-lite` | `ThinkingLevel.HIGH` (35 s) / `ThinkingLevel.MINIMAL` (25 s); shared `systemInstruction` | Text prompt (P1, P2, stats, specials, stage mechanic, optional career & H2H records) -> streamed `GenerateContentResponse.text` chunks |
| `FightCoachViewModel.analyzeMatch` / `askFollowUp` | `model.startChat(history).sendMessageStream(prompt)` | `gemini-4-carbon` / `gemini-3.5-flash-lite` | Same as above; `history` clamped to 14 `Content` items (initial turn + 6 follow-up pairs) | Telemetry prompt (+ optional prior rematch baseline) or user question -> streamed text chunks |
| `ArtStudioViewModel.generateFighterPortrait` | `model.generateContent(prompt)` | `gemini-nano-banana-3` / `gemini-nano-banana-2.1` | `responseModalities = [IMAGE]`, `imageConfig` omitted (1:1 1K baseline); 60 s each | Text prompt with fighter hex palette, motif, style, twist -> first `ImagePart.image` (`Bitmap`) |
| `ArtStudioViewModel.generateKeyArt` / `generateArenaConcept` / `generateVictoryPoster` | `model.generateContent(prompt)` | `gemini-nano-banana-3` / `gemini-nano-banana-2.1` | `responseModalities = [IMAGE]`, `AspectRatio.LANDSCAPE_16x9`, `ImageSize.SIZE_1K`; 60 s each | Text prompt (key art / stage / telemetry poster) -> first `ImagePart.image` (`Bitmap`) |
| `ArtStudioViewModel.editCurrentArt` | `model.generateContent(content { image(bmp); text(prompt) })` | `gemini-nano-banana-3` / `gemini-nano-banana-2.1` | Matches active mode's wide/square config; 60 s each | Multimodal (`Bitmap` + edit instruction with mode guard) -> first `ImagePart.image` (`Bitmap`) |

### State Management Structure
- **`GameViewModel` (`AndroidViewModel`):** Owns `route`, `settingsReturnRoute`, `gameMode`, `settings`, `fighterRecords`, `headToHeadRecords`, `arcadeProgress`, `survivalProgress`, `clearedComboTrials` (`stateIn` Eagerly), `selectedP1` (default `seraph`), `selectedP2` (default `titan`), `selectedStage` (default `ruined_sector`), `isP2Human`, `arcadeStageIndex`, `lastCompletedArcadeScore`, `lastCompletedArcadeStreak`, `survivalWave`, `survivalLastClearedStreak`, `survivalCarryHealthFraction`, `trainingDummyPreset`, `combatSnapshot`, `lastTelemetry`, `turntablePreviewAction`, `turntablePreviewFrame` (`StateFlow`s), plus `sparkEvents` (buffer 32) and `vfxEvents` (buffer 48) `SharedFlow`s.
- **`FightCoachViewModel` (`ViewModel`):** Owns `uiState: StateFlow<CoachUiState>` and `scoutingState: StateFlow<ScoutingUiState>`, plus in-memory `history`, `displayMessages`, `lastTelemetrySnapshot`, and `priorMatchTelemetry`.
- **`ArtStudioViewModel` (`AndroidViewModel`):** Owns `uiState: StateFlow<ArtGenUiState>`, `fighterPortraits: StateFlow<Map<String, Bitmap>>`, `stageArt: StateFlow<Map<String, Bitmap>>`, `customKeyArt: StateFlow<Bitmap?>`, `savedPosters: StateFlow<List<PosterGalleryItem>>`, `statusBanner: StateFlow<ArtStatusBanner?>`, plus in-memory `undoStack` (max 2) and `inspectSeq: AtomicLong`.
- **Transient UI state:** `turntableFighter`, `artStudioLaunch`, `showLaunchSplash`, `menuContentReady`, `hasMountedGl`, `pendingVsClash`, `lastVsClash`, `isCombatPaused`, `floatingTexts`, `floatingClockMs`, and `CombatKeyboardController` live in `remember` inside `AetherClashRoot`; `GamepadInputRouter` lives on `MainActivity`.

### Auth, Permissions & Security Model
- **User authentication:** None. The app is single-user with no accounts or login.
- **App attestation:** Firebase App Check (`AppCheckConfig.kt`). Debug builds install `DebugAppCheckProviderFactory` (accepting `FIREBASE_APPCHECK_DEBUG_TOKEN` via launch `Intent` extra; ignored by Secrets plugin in `app/build.gradle.kts`). Release builds look up string resource `recaptcha_site_key` (defined in `app/src/main/res/values/firebase_applet_config.xml` and protected from resource shrinking by `app/src/main/res/raw/keep.xml`) via `Resources.getIdentifier` and install `RecaptchaAppCheckProviderFactory`.
- **Network & manifest permissions:** `android:usesCleartextTraffic="false"` is set on `<application>`. `android.permission.INTERNET` is the only declared permission (install-time normal permission). No runtime/dangerous permissions (`CAMERA`, `RECORD_AUDIO`, `READ_MEDIA_*`, `LOCATION`, `VIBRATE`) are declared or requested.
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

# Optional: decode root debug.keystore manually (also runs automatically via decodeDebugKeystore before debug tasks)
./gradlew :app:decodeDebugKeystore
```
The configuration-cache-safe `DecodeDebugKeystoreTask` (`decodeDebugKeystore` in `app/build.gradle.kts`) automatically decodes `debug.keystore.base64` into `debug.keystore` whenever `debug.keystore` is absent before debug signing/packaging tasks (and is skipped when it already exists).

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
# Run all 87 offline JVM + Robolectric unit tests (no emulator required)
./gradlew :app:testDebugUnitTest

# Run Android Lint on the debug variant
./gradlew :app:lintDebug

# Run a single test class
./gradlew :app:testDebugUnitTest --tests "com.example.CombatEngineTest"
```
Current test suite (`app/src/test/java/com/example/`, 101 `@Test` methods total across 13 files):
- `CombatEngineTest.kt` (33 tests) — roster/stage counts, intro/round flow, damage, projectiles, clash, perfect parry & reflect, grab/throw tech, stamina, multi-hit, sweep/launcher, air attacks, stage hazards, guard break, debug boxes, sidestep, 6-frame buffer, EX special, counter-hit, crouch block, input history, combo trials, cancels, wake-up roll, Aether Burst, training reset, wall bounce, perfect KO, training health clamp, difficulty, combo damage, `seraph` and `titan` specials.
- `ExampleRobolectricTest.kt` (15 tests) — context string lookup, `PlayerPrefsRepository` cleared trials, `GameViewModel` showcase/swap/reset/practice/arcade score & progression/featured clash defaults, `computeMatchAccuracyPercent` & `computeMatchGrade`, `CombatGLSurfaceView` `TextureView` superclass check, `ArtStudioViewModel` idle/save/clear/bundled key art inspect, `ArtShareHelper` sanitization/export/pruning.
- `CombatWaveOneTest.kt` (8 tests) — pure-JVM coverage for `TrainingRecorder`, `CombatEngine` (local 2P, `roundsToWin = 1`, Survival carry-over, reset safety), `CombatFrameDataCatalog`, `shouldStackPanes`, and `LiveInputLatch`.
- `WaveOneUpgradesTest.kt` (8 tests) — Robolectric coverage for `buildArcadeLadder` & boss rotation, Arcade persistence, Survival carry-over & streaks, local 2P stats skip, selective `clearProgress`, rematch-aware scouting, Victory Poster gallery, and `GamepadInputRouter`.
- `AuditFixesTest.kt` (7 tests) — `calloutHapticKey`, `buildCoachMatchKey`, `computeInSampleSize`, `isTransientAiFailure`, `ArtStatusBanner`, `computeAdaptiveGridColumns`, and opaque catalog colors.
- `ArtStudioPromptTest.kt` (6 tests) — prompt builders, `rgbToHex`, `artFileName` sanitization, model IDs, transient classifier, `UE5_CINEMATIC`.
- `WaveThreeUiSmokeTest.kt` (5 tests) — Robolectric Compose `ActivityScenario` smoke tests for Continue Survival, Character Select `VS CPU`/`VS P2` toggle, Settings ramp/presets/gamepad tab/reset dialog, Training 3-slot/`RND` HUD bar, and Art Studio Victory Poster filter chips.
- `SettingsPersistenceTest.kt` (4 tests) — slider clamping/live audio sync until `persistSettings()`, `closeSettings()` flush, concurrent DataStore preservation, and generation cancellation banner.
- `CombatWaveThreeTest.kt` (4 tests) — pure-JVM tests for `AiFighterProfile` (all 10 styles), `SurvivalDifficultyScaler`, 3-slot `TrainingRecorder` random playback, and `ControlBindings` swap/serialization/reset.
- `WaveThreeUpgradesTest.kt` (4 tests) — Robolectric tests for DataStore Survival active run/per-fighter bests/Wave 3 settings, poster JSON sidecar roundtrip/legacy fallback/`filterPosters`, custom rebound `GamepadInputRouter`, and `CombatAiBrain` cooldown trigger clearing.
- `CombatArchitectureBoundaryTest.kt` (3 tests) — reflective `CombatEngine` check plus source-import assertions keeping `engine/` and `model/` pure-JVM.
- `UiFlowsSmokeTest.kt` (2 tests) — Robolectric Compose smoke tests for Settings hazard toggle + return and Controls Guide / Art Studio mode-and-target switching.
- `LaunchToFightSmokeTest.kt` (1 test) — Robolectric Compose smoke test from splash -> Versus -> Character Select -> Stage Select -> VS banner -> Combat -> Pause -> Main Menu.

Instrumented tests (`connectedAndroidTest`) cannot run here because no `app/src/androidTest/` directory or emulator exists in the container.

### Deployment Target / Process
- **Target:** Android APK / Google Play AAB (`applicationId = "com.aistudio.aetherclash.vqrkzm"`).
- **Signing (`app/build.gradle.kts`):**
  - `debug`: uses `${rootDir}/debug.keystore` (`androiddebugkey` / `android`), auto-decoded from `debug.keystore.base64` by `decodeDebugKeystore` if missing.
  - `release`: reads `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, with fixed alias `"upload"`. Do not remove or modify `signingConfigs` or `debug.keystore.base64` (required by AI Studio).
- **Release flags:** `isCrunchPngs = false`, `isMinifyEnabled = true`, `isShrinkResources = true`, `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")`, `app/src/main/res/raw/keep.xml` (keeps `@string/recaptcha_site_key` for `Resources.getIdentifier` lookup), `dependenciesInfo { includeInApk = false; includeInBundle = true }`.
- **Platform sync:** Keep `app_name` in `app/src/main/res/values/strings.xml` synchronized with `name` in `metadata.json`, and preserve `"MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"` in `metadata.json`.
- **CI/CD:** `.github/workflows/android-ci.yml` runs on pushes and pull requests to `main`/`master` (`ubuntu-latest`, Temurin JDK 21, `gradle/actions/setup-gradle@v4`): decodes `debug.keystore` if absent, runs `./gradlew --stacktrace :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`, and uploads test/lint reports on failure.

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
- **Unit test names:** `CombatEngineTest.kt` and `CombatArchitectureBoundaryTest.kt` use `camelCase`; `ArtStudioPromptTest.kt`, `AuditFixesTest.kt`, `ExampleRobolectricTest.kt`, `LaunchToFightSmokeTest.kt`, `SettingsPersistenceTest.kt`, and `UiFlowsSmokeTest.kt` use backticked English sentences.

### Folder Organization Rules
- Keep `com.example.engine` and `com.example.model` completely free of `android.*` and `androidx.*` imports (enforced by `CombatArchitectureBoundaryTest`).
- Place full-screen destinations in `ui/screens/` and reusable overlays/HUD pieces in `ui/components/`.
- Keep Firebase AI and App Check code inside `com.example.ai/`.
- Keep OpenGL ES 3.0 shaders, meshes, EGL threading, and 3D renderers inside `com.example.gl/`.
- Prefer keeping source files modular (many existing files currently exceed 500 lines; see Section 9).

### Import Ordering & Formatting
- `kotlin.code.style=official` (4-space indentation in Kotlin; 2-space indentation is used in `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts`).
- `android.nonTransitiveRClass=true` (always import `com.example.R` explicitly).
- Imports are generally grouped alphabetically by package (`android.*`, `androidx.*`, `com.example.*`, `com.google.*`, `kotlinx.*`, `java.*`, `kotlin.*`) without wildcard imports, though a few minor ordering inconsistencies remain (e.g., `PostMatchScreen.kt`).
- No automated formatter (`ktlint`/`spotless`) or static analyzer (`detekt`) is configured.
- Data classes holding `FloatArray` override `equals`/`hashCode` by `id`; `CombatSnapshot` uses referential equality (`===`).

### Commit & Branch Conventions
- `⚠️ UNCLEAR — verify` — there is no `.git/` directory, commit history, `CONTRIBUTING.md`, or PR template in this workspace.

---

## 9. Known Issues, TODOs & Tech Debt

### TODO / FIXME / HACK / XXX Comments
None found (`0` matches across `app/`, `gradle/`, `build.gradle.kts`, and `settings.gradle.kts`).

### `@Suppress` / `@SuppressLint` Annotations (7 Total)
| File & Line | Annotation | Reason |
| :--- | :--- | :--- |
| `app/src/main/java/com/example/MainActivity.kt:133` | `@SuppressLint("RestrictedApi")` | Suppresses AndroidX `ComponentActivity.dispatchKeyEvent` false-positive `@RestrictTo` lint error while overriding public `Activity.dispatchKeyEvent` for hardware gamepad routing |
| `app/src/main/java/com/example/gl/GlTextureThread.kt:31` | `@Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")` | Uses `java.lang.Object()` monitor lock for `wait()` / `notifyAll()` |
| `app/src/test/java/com/example/CombatEngineTest.kt:1073` | `@Suppress("UNCHECKED_CAST")` | Reflective access to private engine state in test |
| `app/src/test/java/com/example/ExampleRobolectricTest.kt:334` | `@Suppress("UNCHECKED_CAST")` | Reflective test setup/inspection |
| `app/src/test/java/com/example/ExampleRobolectricTest.kt:486` | `@Suppress("UNCHECKED_CAST")` | Reflective test setup/inspection |
| `app/src/test/java/com/example/WaveOneUpgradesTest.kt:190` | `@Suppress("UNCHECKED_CAST")` | Reflective `_lastTelemetry` setup in Survival test |
| `app/src/test/java/com/example/WaveOneUpgradesTest.kt:329` | `@Suppress("UNCHECKED_CAST")` | Reflective `_uiState` setup in poster gallery test |

### Known Bugs & Rough Edges
1. **Legacy class name (`CombatGLSurfaceView.kt:47`):** Named `*GLSurfaceView` even though it extends `TextureView`.
2. **Synchronous `commit = true` in debug App Check bootstrap (`AppCheckConfig.kt:36`):** Intentionally kept synchronous via `prefs.edit(commit = true)` because `DebugAppCheckProviderFactory` reads `SharedPreferences` immediately afterward (runs in debug builds only when `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra is supplied).
3. **Unused `aether_cyan` XML color:** `res/values/colors.xml` keeps `aether_cyan` for template/audit compatibility (unused in XML; Compose uses `Color.kt`).
4. **PNG compression quality parameter ignored (`ArtShareHelper.kt` / `ArtStudioViewModel.kt`):** Android ignores the quality argument on `Bitmap.CompressFormat.PNG` (lossless).

### Incomplete Features
- No online multiplayer or cloud sync/accounts.
- Partial localization: `app/src/main/res/values/strings.xml` contains `app_name` plus 71 Wave 1 strings; older pre-existing UI screens still hold hardcoded English strings.
- All 10 fighters and all 13 stages now ship with pre-bundled raster artwork (`BundledArtCatalog.kt`, `res/drawable/img_*.jpg`, optimized to 512×512 portraits and 1024×576 stage backdrops).
- No portrait-mode layout or `NavigationRail` (`PostMatchScreen`, `SettingsScreen`, and `ArtStudioModal` stack under `600.dp`, and roster/stage grids adapt `2..4` columns).
- Single-slot in-memory `TrainingRecorder` (no multi-slot save/random playback across slots).
- Single-weight static `.ttf` fonts (relying on Compose `FontSynthesis.All` rather than distinct multi-weight font binaries).

### Performance Concerns & Large Files
- **Compose BOM pinned to `2026.06.01`:** Newer Compose BOMs (`1.12+` / `2026.11.01`) require `compileSdk 37` and AGP `9.2+`, while the project is currently pinned to `compileSdk 36.1` and AGP `9.1.1`.
- **Unused KSP entry in catalog:** `google-devtools-ksp` (`2.3.14`) is no longer applied in `build.gradle.kts` or `app/build.gradle.kts`, and the template `androidTestImplementation` lines are commented out while no `androidTest/` directory exists.
- **Files exceeding 500 lines (`22` of `61` Kotlin files; `27,917` lines total across `51` main + `10` test files):**

| File | Lines | File | Lines |
| :--- | :--- | :--- | :--- |
| `app/src/main/java/com/example/engine/CombatEngine.kt` | 2,173 | `app/src/main/java/com/example/gl/ShaderProgram.kt` | 791 |
| `app/src/main/java/com/example/gl/FighterRenderer3D.kt` | 1,402 | `app/src/main/java/com/example/ui/components/CinematicOverlays.kt` | 757 |
| `app/src/test/java/com/example/CombatEngineTest.kt` | 1,250 | `app/src/main/java/com/example/model/CombatModels.kt` | 745 |
| `app/src/main/java/com/example/gl/CombatGLSurfaceView.kt` | 1,210 | `app/src/main/java/com/example/gl/MeshPrimitives.kt` | 699 |
| `app/src/main/java/com/example/viewmodel/GameViewModel.kt` | 1,070 | `app/src/main/java/com/example/ui/screens/CombatHudOverlay.kt` | 695 |
| `app/src/main/java/com/example/gl/ArenaRenderer3D.kt` | 1,016 | `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt` | 685 |
| `app/src/main/java/com/example/ai/ArtStudioViewModel.kt` | 1,002 | `app/src/main/java/com/example/ui/screens/MainMenuScreen.kt` | 628 |
| `app/src/main/java/com/example/ui/components/ArtStudioModal.kt` | 954 | `app/src/main/java/com/example/ui/components/CombatControlsCluster.kt` | 606 |
| `app/src/main/java/com/example/MainActivity.kt` | 919 | `app/src/main/java/com/example/gl/FighterPoseSolver.kt` | 604 |
| `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt` | 907 | `app/src/test/java/com/example/ExampleRobolectricTest.kt` | 556 |
| `app/src/main/java/com/example/ui/screens/CharacterSelectScreen.kt` | 811 | `app/src/main/java/com/example/ui/components/CombatMeterBars.kt` | 530 |

---

## 10. Open Areas for Improvement

### 🚀 New feature ideas
1. ~~**Bundled artwork pack for remaining fighters & stages (Wave 2)**~~ — ✅ Completed (`img_portrait_*.jpg`, `img_stage_*.jpg`, wired in `BundledArtCatalog.kt`).
2. ~~**Multi-slot training recorder with randomized playback (Wave 3)**~~ — ✅ Completed (`TrainingRecorder.SLOT_COUNT = 3`, `1`/`2`/`3` & `RND` HUD controls).
3. ~~**Survival resume & per-fighter leaderboard (Wave 3)**~~ — ✅ Completed (`Continue Survival` on Main Menu, `perFighterBest`, `S<n>W` badges, pending VS-banner matchup preservation).
4. **Online matchmaking or cloud profile sync:** Add Firebase Auth (Google Sign-In via Credential Manager) and Firestore (or a relay backend for multiplayer) to sync records, combo trials, and Survival streaks across devices.

### ✨ Existing-feature enhancements
5. ~~**Custom touch layout presets & keyboard/gamepad remapping (Wave 3)**~~ — ✅ Completed (`ControlBindings`, `TouchLayoutPreset`, `ControlRemapSection`). Optional follow-up: freeform per-button drag positioning.
6. ~~**Victory poster metadata & filtering (Wave 3)**~~ — ✅ Completed (`poster_<ts>.json` sidecars, legacy fallback, `PosterFilter` chips).
7. ~~**Fighter-aware CPU AI & Survival scaling (Wave 3)**~~ — ✅ Completed (`AiFighterProfile`, `SurvivalDifficultyScaler`, toggleable Settings switch, VS banner `TIER UP` badge).
8. ~~**Dynamic `RoundPips` count for Survival**~~ — ✅ Completed (`roundsToWin` passed from `CombatHudOverlay.kt` into `FighterStatusBar`/`RoundPips`).

### 🎨 UI polish opportunities
9. **Centralize `Dimens` & finish adopting `AetherShapes`:** Add `ui/theme/Dimens.kt` and replace remaining inline `RoundedCornerShape(...)` calls with `MaterialTheme.shapes` tokens from `AetherShapes`.
10. ~~**Raise residual sub-`10.sp` labels**~~ — ✅ Completed in `RosterCards.kt` and `StageSelectScreen.kt`. Remaining follow-up: run WCAG contrast audit and add true multi-weight `.ttf` binaries when available from the font source.

### 🧭 UX flow improvements
11. **Complete string extraction for full localization (Wave 4):** Migrate the remaining ~190 hardcoded English strings across older composables into `app/src/main/res/values/strings.xml`.
12. ~~**Menu gamepad focus rings (Wave 3)**~~ — ✅ Completed (`Modifier.menuFocusableCard` applied across Main Menu, Character Select, Stage Select, Post-Match, Settings, and Poster Gallery). Follow-up: verify full D-pad traversal order on a physical controller.
13. **Portrait & foldable `WindowSizeClass` adaptation:** Complement `< 600.dp` `shouldStackPanes` stacking with full portrait layouts and a `NavigationRail` on expanded displays.

### 🐛 Likely bug fixes
14. ~~**Clear one-shot booleans in `CombatAiBrain` cached input**~~ — ✅ Completed (covered by `CombatWaveOneTest` and `WaveThreeUpgradesTest`).
15. **Add regression coverage for audio mute/unmute & coach fallback reset:** Add unit tests covering `CombatAudioEngine` mute/unmute suspension behavior and `FightCoachViewModel` fallback reset to `Loading`.

### ⚡ Performance / code-quality wins
16. **Split oversized engine, renderer & ViewModel files (Wave 4):** Modularize `CombatEngine.kt`, `FighterRenderer3D.kt`, `CombatGLSurfaceView.kt` (also renaming from `*GLSurfaceView`), `ArenaRenderer3D.kt`, `GameViewModel.kt`, and `ArtStudioViewModel.kt` into focused helpers under 500 lines.
17. ~~**Expand Compose UI smoke tests for new modes (Wave 3)**~~ — ✅ Completed (`WaveThreeUiSmokeTest.kt`: Continue Survival, `VS CPU`/`VS P2`, Settings ramp/presets/remap/reset, Training 3-slot/`RND` HUD, and Poster filter chips).
18. **Upgrade toolchain when moving to API 37:** When bumping `compileSdk` to `37` and AGP to `9.2+`, advance `composeBom` from `2026.06.01` to the latest compatible stable BOM and prune unused `google-devtools-ksp` if unneeded.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
| :--- | :--- |
| App name / launcher label | `app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `metadata.json` |
| `applicationId`, SDK versions, dependencies, signing, `decodeDebugKeystore` | `app/build.gradle.kts`, `gradle/libs.versions.toml` |
| R8 shrinking rules & preserved resources | `app/proguard-rules.pro`, `app/src/main/res/raw/keep.xml` |
| CI workflow (build, unit tests, lint) | `.github/workflows/android-ci.yml` |
| Auto Backup / device transfer rules | `app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml` |
| Orientation lock, permissions, `FileProvider` | `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml` |
| Adaptive & monochrome launcher icon | `app/src/main/mipmap-anydpi-v26/ic_launcher*.xml`, `app/src/main/res/drawable/ic_launcher_*.xml` |
| Navigation routes, `AnimatedContent`, deferred GL viewport & overlay wiring | `app/src/main/java/com/example/MainActivity.kt` (`AetherClashRoot`, `CombatRouteOverlay`, `PersistentGlViewport`) |
| Single & split-2P keyboard bindings | `app/src/main/java/com/example/viewmodel/CombatKeyboardController.kt` |
| Single & dual hardware gamepad routing | `app/src/main/java/com/example/viewmodel/GamepadInputRouter.kt` |
| Custom key/gamepad bindings & touch layout presets | `app/src/main/java/com/example/model/ControlBindings.kt`, `app/src/main/java/com/example/ui/components/ControlRemapSection.kt` |
| Menu gamepad/keyboard D-pad focus rings | `app/src/main/java/com/example/ui/components/MenuFocusModifier.kt` |
| Thread-safe P1/P2 input latch | `app/src/main/java/com/example/viewmodel/LiveInputLatch.kt` |
| Theme colors, shapes, `CatalogColors` & typography | `app/src/main/java/com/example/ui/theme/Color.kt`, `CatalogColors.kt`, `Shape.kt`, `Theme.kt`, `Type.kt`, `res/values/colors.xml` |
| Bundled fonts | `app/src/main/res/font/orbitron.ttf`, `plus_jakarta_sans.ttf` |
| Fighter stats, palettes, specials | `app/src/main/java/com/example/model/FighterCatalog.kt` |
| Stage lighting, particles, hazards | `app/src/main/java/com/example/model/StageCatalog.kt` |
| Adaptive grid columns & `< 600.dp` stacking helper | `app/src/main/java/com/example/ui/components/AdaptiveLayout.kt` |
| Procedural fighter emblem & roster cards | `app/src/main/java/com/example/ui/components/FighterPortraitEmblem.kt`, `RosterCards.kt` |
| AI scouting briefing modal | `app/src/main/java/com/example/ui/components/ScoutingModalCard.kt` |
| Move frame windows, advantage math, cancel tags, trials | `app/src/main/java/com/example/model/CombatModels.kt` (`ActionType`, `CombatFrameDataCatalog`, `ComboTrialsCatalog`) |
| Combat physics, hitboxes, cancels, parry, clash | `app/src/main/java/com/example/engine/CombatEngine.kt` |
| 6-frame input buffer, input history, trial tracker | `app/src/main/java/com/example/engine/CombatInputBuffer.kt` |
| 3-slot training dummy record & random playback | `app/src/main/java/com/example/engine/TrainingRecorder.kt` |
| CPU AI, fighter style profiles & Survival difficulty scaler | `app/src/main/java/com/example/engine/CombatAiBrain.kt`, `app/src/main/java/com/example/engine/AiFighterProfile.kt` |
| 60 Hz loop, dynamic Arcade, resumable Survival, local 2P, settings | `app/src/main/java/com/example/viewmodel/GameViewModel.kt` |
| DataStore persistence keys, H2H, active Survival, bindings, `clearProgress` | `app/src/main/java/com/example/data/PlayerPrefsRepository.kt`, `CombatModels.kt` |
| OpenGL render passes, HDR/shadow/bloom, camera | `app/src/main/java/com/example/gl/CombatGLSurfaceView.kt`, `GlTextureThread.kt` |
| GLSL ES 300 shaders & visual styles | `app/src/main/java/com/example/gl/ShaderProgram.kt` |
| 3D fighter geometry, poses, procedural stages | `app/src/main/java/com/example/gl/FighterRenderer3D.kt`, `FighterPoseSolver.kt`, `ArenaRenderer3D.kt`, `MeshPrimitives.kt` |
| Synthesized SFX, combat music, TTS announcer | `app/src/main/java/com/example/audio/CombatAudioEngine.kt` |
| Pre-bundled artwork mapping & drawables | `app/src/main/java/com/example/ai/BundledArtCatalog.kt`, `app/src/main/res/drawable/img_*.jpg` |
| Shared transient AI failure classifier | `app/src/main/java/com/example/ai/AiFailureClassifier.kt` |
| AI Scouting (rematch-aware) & Post-Match Coach | `app/src/main/java/com/example/ai/FightCoachViewModel.kt` |
| Post-match accuracy % & `S`/`A`/`B`/`C` grading | `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt` |
| AI Art Studio prompts, models, poster sidecars/filters, undo | `app/src/main/java/com/example/ai/ArtStudioViewModel.kt` |
| AI Art Studio UI modal, preview & filterable poster strip | `app/src/main/java/com/example/ui/components/ArtStudioModal.kt`, `ArtStudioPreviewStates.kt`, `PosterGalleryStrip.kt` |
| PNG export & Android share sheet | `app/src/main/java/com/example/ai/ArtShareHelper.kt` |
| Firebase App Check (debug/release) | `app/src/main/java/com/example/ai/AppCheckConfig.kt`, `app/src/main/res/values/firebase_applet_config.xml` |
| HUD bars, floating text, touch joystick/buttons | `app/src/main/java/com/example/ui/components/CombatMeterBars.kt`, `CombatControlsCluster.kt` |
| Launch splash, VS clash banner, portrait resolver | `app/src/main/java/com/example/ui/components/CinematicOverlays.kt` |
| Training HUD bar, 3-slot/RND, tape, trials, frame data | `app/src/main/java/com/example/ui/components/TrainingHudPanels.kt` |
| Controls reference modal & reset progress dialog | `app/src/main/java/com/example/ui/components/ControlsGuideModal.kt`, `ResetProgressDialog.kt` |
| Offline unit, Robolectric & Compose smoke tests | `app/src/test/java/com/example/*.kt` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
