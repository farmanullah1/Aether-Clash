# Aether Clash — Codebase Architecture & Developer Guide

## 1. Project Overview

**App Name:** Aether Clash (`applicationId`: `com.aistudio.aetherclash.vqrkzm`, `namespace`: `com.example`)  
**One-Line Description:** Native Android 1v1 3D fighting game powered by OpenGL ES 3.0 (`TextureView` + `EGL14`), Jetpack Compose, procedural `SoundPool` + `AudioTrack` audio, and Firebase AI Logic (Gemini scouting/coaching & Nano Banana 3 custom artwork generation/editing).  
**Long Description:** Aether Clash is a landscape-locked (`sensorLandscape`), arcade-style 1v1 3D fighting game built in Kotlin without external 3D model files, third-party game engines, or pre-bundled audio assets. All 10 fighters, 13 arenas, articulated keyframe poses, lighting passes, afterimage trails, slash ribbons, particles, and sound effects/music are generated procedurally on-device, complemented by 5 pre-bundled high-resolution offline artwork drawables (Android Clash hero key art, Seraph portrait, Titan portrait, Ruined Sector backdrop, and launcher emblem). Combat runs at a deterministic 60Hz (`FIXED_STEP_NS = 16_666_667L`) on a `Dispatchers.Default` fixed-timestep accumulator inside a pure-Kotlin simulation engine (`CombatEngine`, `CombatInputBuffer`, `CombatAiBrain`) decoupled from Android UI/GL APIs. Rendering uses a calibrated linear-space 6-pass OpenGL ES 3.0 pipeline (`CombatGLSurfaceView` extending `TextureView` on a dedicated non-blocking `GlTextureThread` `EGL14` thread with incremental 7-stage startup warmup, `GL_RGBA16F` half-float HDR FBOs when supported on hardware GPUs, and `GL_RGBA8` fallback) across three selectable visual styles (`Realistic PBR`, `Cel-Shaded Anime`, `Neon Arcade`), directional PCF shadow mapping, analytical sky IBL, dynamic projectile/aura/hit-spark point lighting, impact FOV kick, and half-res Gaussian bloom + ACES Filmic tone mapping. Gameplay spans three modes (`ARCADE`, `VERSUS`, `TRAINING`) featuring a 6-frame input buffer, 3D Z-lane sidesteps, 3-hit light chains, on-hit & on-block Special/EX cancels, Jump-cancels, Projectile Clashes (`CLASH!` / `EX PIERCE!`), directional Wake-up Rolls (`WAKEUP_ROLL`), `50%` meter Aether Burst (`AETHER_BURST`) combo breakers, EX Specials (`35%` meter), Counter-Hit callouts, wall-bounces, directional sweeps and anti-air launchers, air combos/air specials, guard gauge + `GUARD_BREAK`, 7-frame perfect parries (reflecting projectiles), throws, `ULTIMATE` arts, 3D projected impact text, input-history tape, and per-fighter Combo Trials (30 total). Firebase AI Logic streams pre-match scouting briefings, provides high-thinking post-match coaching grounded in `MatchTelemetry`, and powers the in-app **AI Art Studio** (`gemini-nano-banana-3`) to generate, conversationally edit, and locally equip custom 16:9 key art (with the featured editable Android Clash UE5 preset), fighter portraits, arena concept art, and post-match victory posters.  
**Problem It Solves / Target Users:** Delivers a self-contained, playable mobile 3D fighter with tournament-fighter depth (input buffering, cancels, clashes, wakeup rolls, burst breakers, frame advantage, hitbox/hurtbox visualization, combo trials, EX/sidestep defense), actionable AI telemetry coaching, and runtime AI artwork customization for fighting-game players and Android developers building native OpenGL ES + Gemini AI Logic apps.  
**Current Stage:** Polished playable MVP / feature-complete single-player + training prototype (all core combat including Throw Tech, Perfect Rounds, cumulative combo damage & symmetric P2 projectile combo/meter tracking, 10 fighters including Seraph & Titan, 13 stages including Ruined Sector, calibrated HDR rendering on a non-blocking `TextureView` + `EGL14` host with staged warmup, pre-bundled Android Clash key art powering the adaptive launcher icon, `LaunchSplashOverlay`, toggleable `MainMenuScreen` backdrop (`menuCinematicBackdrop`), `VsClashBannerOverlay`, featured character/stage cards, and `FighterPortraitVisual` avatars on the combat HUD and post-match screen, directional camera shake & orbiting low-angle victory framing, cached procedural SFX w/ pitch randomization & 4-bar tension-driven dynamic music, deferred `TextToSpeech` init, DataStore persistence + Arcade Run Continue w/ saved fighter restore & persistent per-fighter Combo Trial mastery, Training Lab quick reset & HP clamping, Character Select Randomizer/Swap, 4-node Arcade Gauntlet strip & cycling 3D move preview, zero-latency touch controls w/ toggleable haptic feedback (`hapticsEnabled`), pre-match scouting, post-match AI coach with quick-prompts & grading, Nano Banana 3 AI Art Studio with `KEY_ART` / Android Clash preset, conversational editing, local PNG persistence & zero-permission `FileProvider` sharing (`ArtShareHelper`), Controls Guide modal, and 56 offline unit/Robolectric tests are implemented; local 2-player controller/pass-and-play and cloud leaderboard sync are not implemented).

### Top-Level Repository Layout

```text
.
├── .env.example                 # Secrets Gradle Plugin default properties notice (no GEMINI_API_KEY needed)
├── .gitignore                   # Ignores build artifacts, .env, debug.keystore, local.properties
├── agent.md                     # This codebase documentation file
├── build.gradle.kts             # Root Gradle plugin declarations (AGP, Kotlin Compose, KSP, Secrets, Google Services)
├── gradle.properties            # JVM args (-Xmx4g), parallel/caching/config-cache, missing google-services passthrough
├── gradlew                      # Gradle wrapper script
├── metadata.json                # AI Studio platform identity & server-side Gemini capability flag
├── settings.gradle.kts          # Repositories (google, mavenCentral) & rootProject.name ("Aether Clash")
├── gradle/                      # Gradle wrapper & Version Catalog (libs.versions.toml)
└── app/
    ├── build.gradle.kts         # Android application module config, signingConfigs, Firebase/Compose/Test deps
    ├── google-services.json     # Provisioned Firebase project configuration
    ├── proguard-rules.pro       # ProGuard template rules (minification disabled in release buildType)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml          # INTERNET permission, GLES 3.0 requirement, FileProvider, Theme.AetherClash, MainActivity
        │   ├── java/com/example/            # Kotlin source packages (ai, audio, data, engine, gl, model, ui, viewmodel)
        │   └── res/                         # Fonts (Orbitron, Plus Jakarta Sans), adaptive launcher icon, 5 bundled drawables, values, XML (file_paths, backup)
        └── test/java/com/example/           # Pure JVM CombatEngine tests, architecture boundary test, Robolectric test
```

---

## 2. Tech Stack

### Languages, Frameworks & Libraries (`gradle/libs.versions.toml` & `app/build.gradle.kts`)

| Category | Technology / Artifact | Version | Notes |
| --- | --- | --- | --- |
| Language | Kotlin (with AGP built-in support) | `2.4.21` | `kotlin-compose` plugin `2.4.21`; JVM target `11` |
| Build Tooling | Android Gradle Plugin (`agp`) | `9.1.1` | Gradle Kotlin DSL (`.gradle.kts`) |
| Annotation Processing | KSP (`com.google.devtools.ksp`) | `2.3.14` | Enabled in plugins; KSP deps currently commented out |
| Core Android | `androidx.core:core-ktx`, `androidx.activity:activity-compose` | `1.18.0`, `1.10.1` | `enableEdgeToEdge()`, transient system bar hiding |
| UI Framework | Jetpack Compose BOM + Material 3 (`material3`, `material-icons-extended`) | BOM `2024.09.00` | Custom `AetherClashTheme` dark scheme + local `.ttf` fonts |
| Lifecycle & State | `lifecycle-runtime-ktx`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` | `2.8.7` | `ViewModel`, `AndroidViewModel`, `StateFlow`, `collectAsStateWithLifecycle` |
| Persistence | `androidx.datastore:datastore-preferences` | `1.1.7` | Stores settings, fighter W/L/combo records, and arcade progress |
| Async / Concurrency | `kotlinx-coroutines-core`, `kotlinx-coroutines-android` | `1.10.2` | Fixed-step 60Hz loop (`Dispatchers.Default`), Gemini flows, audio |
| 3D Graphics | Android `TextureView` + `EGL14` + OpenGL ES 3.0 (`GLES30`) | Platform (`minSdk 24`, `targetSdk 36`, `compileSdk 36.1`) | Hand-written GLSL `#version 300 es` shaders, VAO/VBO/IBO/FBO, dedicated `GlTextureThread` |
| Audio | Android `SoundPool` + `AudioTrack` + `TextToSpeech` | Platform | Pre-baked WAV bank in `SoundPool`, dynamic 120 BPM music loop, deferred TTS init |
| Cloud AI & Security | Firebase BOM (`firebase-ai`, `firebase-appcheck-recaptcha`, `firebase-appcheck-debug`), `google-services` | BOM `35.1.0`, plugin `4.5.0` | Firebase AI Logic (`Firebase.ai` — Gemini text + Nano Banana 3 image gen/edit) + App Check |
| Secrets Plugin | `secrets-gradle-plugin` | `2.0.1` | Reads `.env` / `.env.example`, ignores `FIREBASE_APPCHECK_DEBUG_TOKEN` |
| Testing | JUnit4 (`4.13.2`), Robolectric (`4.16.1`), `androidx.test:core` (`1.6.1`), `kotlinx-coroutines-test` (`1.10.2`) | Listed | Unit, prompt, boundary reflection, and Robolectric tests |

*Note: `navigation-compose`, `room-*`, `coil-compose`, `retrofit`, `moshi-*`, `okhttp`, `camera-*`, `play-services-location`, `firebase-firestore`, `firebase-auth`, and `credentials` exist in `gradle/libs.versions.toml` and as commented-out dependencies in `app/build.gradle.kts`, but are NOT active.*

### Runtime, Styling & Routing Approach
- **Styling:** Material 3 `darkColorScheme` (`ObsidianVoid` `#07090F` background, `AetherCyan` `#00E5FF` primary, `CrimsonStrike` `#FF2A55` secondary, `SolarGold` `#FFB800` tertiary, `VioletPlasma` `#A855F7` AI Art Studio accent) paired with `Orbitron` (display/headers/labels) and `Plus Jakarta Sans` (body/compact labels) in `app/src/main/java/com/example/ui/theme/`. Window theme is `@style/Theme.AetherClash` (`res/values/themes.xml`, `android:windowBackground = #07090F`).
- **State Management:** Unidirectional `StateFlow` / `SharedFlow` exposed by `GameViewModel`, `FightCoachViewModel`, and `ArtStudioViewModel`, collected in `MainActivity.kt` via `collectAsStateWithLifecycle()`.
- **Routing:** State-driven overlay switching in `MainActivity.kt` (`when (route)` over `ScreenRoute` enum) plus the global `ArtStudioModal` overlay layered on top of a single persistent `CombatGLSurfaceView`, with `BackHandler` inside every non-root screen and modal.
- **Linting / Formatting:** `kotlin.code.style=official` in `gradle.properties`; Android Lint available via Gradle (`./gradlew lint`), no Spotless/ktlint plugin configured.

---

## 3. Architecture

### Module & Data Flow Diagram

```text
+-----------------------------------------------------------------------------------+
| MainActivity.kt (AetherClashRoot)                                                 |
| - Calls configureAppCheck(this, intent) before UI                                 |
| - Auto-pauses active combat on Lifecycle.Event.ON_PAUSE                           |
| - Hardware keyboard handler (WASD/Arrows, Q/E/Z/C/Shift+Vert, J/K/L/R/B/I/O/U, Esc/Tab)|
| - Hosts persistent 3D AndroidView(CombatGLSurfaceView) + Compose screen overlays  |
+-------------------+-----------------------------------+---------------------------+
                    |                                   |
        observes StateFlows / dispatches UI actions     | streams AI scouting & coaching
                    v                                   v
+---------------------------------------+   +---------------------------------------+
| GameViewModel (AndroidViewModel)      |   | FightCoachViewModel & ArtStudioViewModel |
| - route, gameMode, settings, records  |   | - Coach: gemini-4-carbon -> 3.5-flash-lt |
| - Fixed 60Hz nanoTime accumulator     |   | - Art: gemini-nano-banana-3 -> 2.1       |
|   on Dispatchers.Default              |   | - App Check + filesDir/ai_art/*.png      |
| - Emits CombatSnapshot, spark, VFX    |   +------------------------------------------+
+---------+-------------------+---------+
          |                   |
          v                   v
+-----------------------------+   +-------------------------------------------------+
| CombatEngine + Buffers & AI |   | PlayerPrefsRepository & CombatAudioEngine       |
| (Pure Kotlin/JVM)           |   | - DataStore ("aether_clash_prefs")              |
| - CombatInputBuffer (6f)    |   | - SoundPool WAV bank (16 SfxTypes)              |
| - CombatAiBrain (difficulty |   | - AudioTrack dynamic 120 BPM music loop         |
|   + 7 training dummy modes) |   | - Android TextToSpeech announcer                |
| - MatchTelemetry + Trials   |   +-------------------------------------------------+
+---------+-------------------+
          | CombatSnapshot + HitSparkEvent + CombatVfxEvent
          v
+-----------------------------------------------------------------------------------+
| OpenGL ES 3.0 Pipeline (com.example.gl.*)                                         |
| CombatGLSurfaceView -> AetherRenderer                                             |
|  Pass 0: ShadowDepthShader -> ShadowMapTarget (1024/768/512)                      |
|  Pass 1: SkyboxShader + MainPbrShader (IBL/Shadows/PointLights/Styles)            |
|          + OutlineShader (Cel) + FighterRenderer3D (FighterPoseSolver + Trails)   |
|          + ArenaRenderer3D (Stage props, shockwaves, floor cracks) -> sceneFbo    |
|  Pass 2: Emissive rings/slashRibbon/projectiles/sparks/dust -> half-res emissiveFbo|
|  Pass 3: BloomBlurShader separable H/V passes -> blurTargetA -> blurTargetB       |
|  Pass 4: BloomCompositeShader (ACES Filmic + gamma 2.2) -> Screen (FBO 0)         |
|  Pass 5: DebugBoxShader -> Training mode 3D Hurtbox/Hitbox/Startup/Throw overlays |
|  World-to-Screen Projection -> ProjectedFloatingTextLayer in CombatHudOverlay.kt  |
+-----------------------------------------------------------------------------------+
```

### Architectural Patterns & Layer Boundaries
- **MVVM + Pure Simulation Core:** UI screens (`com.example.ui.screens.*`) and reusable HUD/modal modules (`com.example.ui.components.*`) are stateless Composables receiving state slices and lambdas from `MainActivity.kt`. Orchestration lives in `GameViewModel` (`com.example.viewmodel.GameViewModel`), `FightCoachViewModel` (`com.example.ai.FightCoachViewModel`), and `ArtStudioViewModel` (`com.example.ai.ArtStudioViewModel`).
- **Strict JVM Separation (`CombatEngine`):** `CombatEngine.kt`, `CombatInputBuffer.kt`, and `CombatAiBrain.kt` import **zero** `android.*` or `androidx.*` classes—enforced by `CombatArchitectureBoundaryTest.kt` via both Java reflection and source-import scanning. `CombatEngine` communicates side effects solely through constructor callbacks (`onSfx`, `onAnnounce`, `onSpark`, `onVfx`) and immutable `CombatSnapshot` frames.
- **Non-Blocking `TextureView` Single-Context GL Host:** `MainActivity.kt` keeps one opaque `CombatGLSurfaceView` (extending `TextureView`, **not** `GLSurfaceView`) alive across screens so HWUI's `SurfaceSyncGroup` is never blocked waiting on synchronous `SurfaceView` `surfaceRedrawNeededAsync` callbacks. A dedicated `GlTextureThread` (`EGL14`, `ES3`/`ES2` config fallback, `16ms` initial startup yield, `12ms` warm-up stage yield, `16ms` active frame pacing) preserves its `EGLContext` across surface teardown, takes ownership of destroyed `SurfaceTexture` instances (`onSurfaceTextureDestroyed` returns `false` while active) to destroy `EGLSurface` before `st.release()`, handles `EGL_CONTEXT_LOST`/`EGL_BAD_SURFACE` gracefully, and supports non-blocking `onPause()`/`onResume()`/`setRenderActive(false)` (pausing cleanly under `POST_MATCH`, `SETTINGS`, and `ArtStudioModal`). `AetherRenderer` spreads mesh/shader/FBO initialization across 7 incremental stages (`initStage = 0..6`), detects software renderers (`swiftshader`/`llvmpipe`/`softpipe`) to skip `RGBA16F` and cap offscreen FBO size (`960px` max dimension, `512px` shadow map), checks `GL_EXT_color_buffer_float`/`half_float` via `glGetStringi`, and applies `GraphicsQuality.renderScale` strictly inside offscreen FBOs without resizing the `TextureView`.
- **Entry Points:** `com.example.MainActivity.onCreate()` initializes Firebase App Check (`configureAppCheck`), enables dark transparent edge-to-edge (`SystemBarStyle.dark`), hides navigation bars transiently, declares `smallestScreenSize` in `configChanges`, and mounts `AetherClashTheme { AetherClashRoot() }` backed by `ObsidianVoid` (`#07090F`).

---

## 4. Features (Current)

| Feature | Status | Summary & Implementation Anchor |
| --- | --- | --- |
| 1v1 Best-of-3 Combat Engine | ✅ Working | 60Hz fixed-timestep sim, 6-frame `CombatInputBuffer`, hit-stop, K.O. slow-mo, wall-bounce (callout/VFX), Throw Tech (`TECH!`), Perfect Rounds (`PERFECT K.O.!`), cumulative `comboDamage` & symmetric P2 projectile combo/meter tracking, Counter-Hit, Special/EX & Jump cancels, Projectile Clashes, `WAKEUP_ROLL`, `AETHER_BURST`, EX Specials, mid-match `setDifficulty` (`CombatEngine.kt`, `CombatInputBuffer.kt`) |
| 10 Unique Fighters | ✅ Working | Distinct stats, body scales, silhouettes, archetype stances, signature specials, EX specials, ultimates — including featured androids `Seraph` (`ENERGY_BLADE_LUNGE`) & `Titan` (`HYDRAULIC_OVERDRIVE`) (`FighterCatalog.kt`) |
| 13 Distinct 3D Stages | ✅ Working | Custom procedural props & landmarks (e.g., `Ruined Sector` shattered skyscrapers, toppled rebar columns & volumetric shafts; Rooftop glowing edge pylons; Space Station rotating gantry ring), shadow casters on all 13 stages, skyboxes, lighting, and stage mechanics (`StageCatalog.kt`, `ArenaRenderer3D.kt`) |
| 3D Sidestep, Guard Break & Perfect Parry | ✅ Working | Lateral Z-lane `SIDESTEP`, `WAKEUP_ROLL`, `AETHER_BURST` (`50%` meter), guard drain + 72f `GUARD_BREAK`, <=7f Perfect Parry on melee AND projectiles (`CombatEngine.kt`) |
| Air Combos, Air Specials & Extended Juggles | ✅ Working | `AIR_LIGHT` -> `AIR_HEAVY` -> `AIR_SPECIAL`, `LIGHT_2` & anti-air launcher jump-cancels, juggle lift decay (`CombatEngine.kt`) |
| Calibrated 6-Pass OpenGL ES 3.0 3D Engine | ✅ Working | Non-blocking `TextureView` + `GlTextureThread` (`EGL14`), 7-stage incremental startup warmup, FBO-based `renderScale`, software-renderer cap (`960px`/`512px`), linear-space PBR (`srgbToLinear` + ACES), `GL_RGBA16F` HDR FBOs (`GL_RGBA8` fallback), PCF shadows, analytical IBL, dynamic point lights, planar reflection, trails, bloom (`CombatGLSurfaceView.kt`, `GlTextureThread.kt`) |
| Pre-Bundled Key Art & Cinematic Overlays | ✅ Working | 5 offline bundled drawables mapped by `BundledArtCatalog` (hero key art, Seraph/Titan portraits, Ruined Sector backdrop, adaptive launcher icon); `LaunchSplashOverlay` (1150ms zoom, tap-to-skip), `MainMenuScreen` toggleable cinematic backdrop (`LIVE 3D` / `KEY ART`) w/ GL pausing, `VsClashBannerOverlay` (1100ms spring clash banner warming GL shaders before `startMatch()`), and `FighterPortraitVisual` resolver (`CinematicOverlays.kt`, `BundledArtCatalog.kt`) |
| Selectable 3D Visual Styles | ✅ Working | `PBR_REALISTIC` (calibrated baseline), `CEL_ANIME` (3-band toon + backface ink outline), `NEON_ARCADE` (`ShaderProgram.kt`) |
| Dynamic Orbital Camera & Projected Callouts | ✅ Working | Smooth intro sweep; right-of-rail `MenuShowcase` framing; impact FOV punch; slow-orbit low-angle `VICTORY` camera; zooms/orbits on `ULTIMATE_CUTIN`, `GRAB_THROW`, `GUARD_BREAK`, `KO_FINISH`; scratch-buffered world-to-screen projected HUD text (`CombatGLSurfaceView.kt`) |
| Arcade (4-Match Gauntlet w/ Boss) & Versus | ✅ Working | Curated ladder `0 -> 3 -> 6 -> 11` ending at `Final Throne` vs `Drax`/`Nyx`, persistent win streak, best score, saved `fighterId` restore on Continue Run, deferred fresh-run reset in `proceedFromCharacterSelect()`, defeat reset to stage 0, `previewArcadeMatchup()` for VS banner, & preserved completed champion score/streak (`GameViewModel.kt`) |
| Training Mode, Trials, Input Tape & 3D Boxes | ✅ Working | Infinite timer, lethal HP clamp (`>= 1f`), auto-regen, instant `RESET` lab chip (`resetTrainingPositions`, clears partial trial), `training_frames_button`, 7 dummy presets, input history tape, 30 per-fighter Combo Trials w/ deduplicated persistent `"MASTERED"` badges, live `COMBO:` damage readout, 3D hitboxes (`TrainingHudPanels.kt`, `ArenaRenderer3D.kt`) |
| Frame Data, Move List & Controls Guide | ✅ Working | Responsive `FrameDataSideSheet` (with Startup/Active/Recovery bar) backed by `CombatFrameDataCatalog`, cycling live 3D move `PREVIEW` (`SPECIAL` -> `HEAVY` -> `ULTIMATE`), `FRAMES`, swap, `RAND` & 4-node Arcade Gauntlet strip on Character Select, and `ControlsGuideModal` from Main Menu & Pause (`CombatModels.kt`, `ControlsGuideModal.kt`) |
| Procedural Audio (`SoundPool` + Music + TTS) | ✅ Working | 16 cached `v1_*.wav` SFX via `SoundPool` (w/ `0.94f..1.06f` pitch variation on impact/whoosh/block/sidestep), 120 BPM 4-bar `Am -> F -> G -> E7` phase-accumulator tension-scaled music stream (w/ muted idle skip), deferred `400ms` release-guarded `TextToSpeech` callouts (`CombatAudioEngine.kt`) |
| Touch Virtual Controls & Keyboard Input | ✅ Working | Zero-latency pointer-down `SidestepChip`/`ArcadeActionButton` w/ `Role.Button` semantics & toggleable `LocalHapticFeedback` (`hapticsEnabled`), cancel-safe `try/finally` joystick & hold buttons, tactile press scale/glow, stamina-insufficient dimming, conditional pulsing `BURST`, `EX`, `THROW`, `BLOCK`, keyboard w/ `repeatCount == 0` filtering + `B` Burst + `Shift+Vertical` sidestep + `Tab` Training reset + paused-key blocking (`MainActivity.kt`, `CombatControlsCluster.kt`) |
| Pre-Match AI Scout & Post-Match AI Coach | ✅ Working | Streaming Gemini briefings, contextual post-match quick-prompt pills & multi-turn telemetry chat with fallback model (`FightCoachViewModel.kt`) |
| Nano Banana 3 AI Art Studio | ✅ Working | Runtime image generation & conversational multi-turn image editing (`gemini-nano-banana-3`, transient fallback `gemini-nano-banana-2.1`) for 16:9 `KEY_ART` (w/ `ANDROID CLASH PRESET` & verbatim UE5 prompt), 1:1 fighter portraits, 16:9 arena concept art, and 16:9 telemetry-stamped victory posters; bundled preset inspection (`BUNDLED PRESET` badge), 6 style presets (incl. `UE5 8K Render`), quick-edit chips, 2-step undo, local PNG save/equip (`filesDir/ai_art/`), & native PNG share sheet (`FileProvider` via `ArtShareHelper`) (`ArtStudioViewModel.kt`, `ArtStudioModal.kt`, `ArtShareHelper.kt`) |
| Settings & Local Persistence | ✅ Working | Resolution scale (`1.0x`/`0.85x`/`0.70x` via FBO), style, `menuCinematicBackdrop` toggle, `hapticsEnabled` toggle, audio, HUD scale/opacity, hazards, hitboxes, records, arcade save & saved AI artwork (`PlayerPrefsRepository.kt`, `ArtStudioViewModel.kt`) |

### Detailed Feature Breakdown

#### 1. Combat Mechanics & Move Set (`app/src/main/java/com/example/engine/CombatEngine.kt`, `CombatInputBuffer.kt`, `CombatModels.kt`)
- **Match Format:** Best-of-3 rounds (`roundsWon >= 2`), 99-second countdown (`timerSeconds`) in `ARCADE` and `VERSUS`; infinite timer, lethal HP clamping (`>= 1f` so Training never enters `ROUND_END`/`MATCH_OVER`), and idle auto-regeneration (P2 HP, P1 stamina, P1 guard, P1 EX/ultimate meter) in `TRAINING`. Intro phase (`INTRO`) eases the camera in (`introProgress`), announces `"Round 1"` / `"Final Round"` / `"Training"` on start and `"Fight!"` at `phaseFrames == 25`, and displays `IntroControlLegend` before round 1 fights start. Winning a K.O. at full HP triggers a **Perfect Round** (`"PERFECT K.O.!"` banner, `"PERFECT!"` callout, `"Perfect!"` TTS). `setDifficulty()` updates CPU difficulty mid-match.
- **6-Frame Input Buffer (`CombatInputBuffer.kt`):** Queues directional/attack/evasion presses for `6` frames so commands entered during late hit-stop or recovery fire on the first free/cancelable frame (`queueInput`, `mergeForFreeAction`, `consume`).
- **Action Frame Data (`ActionType` & `CombatFrameDataCatalog`):**
  - Grounded chains & cancels: `LIGHT_1` (4f/5f/8f, 5 STM) → `LIGHT_2` (5f/6f/9f, 6 STM, `1.15x`, jump-cancelable on hit) → `LIGHT_3` (6f/7f/13f, 8 STM, `1.45x` knockdown). `LIGHT_1`, `LIGHT_2`, `HEAVY`, and `LOW_SWEEP` all cancel into `SPECIAL` / `EX_SPECIAL` on hit OR block.
  - Directional / Heavy: `LOW_SWEEP` (`crouchHeld` + Light/Heavy; 6f/7f/14f, 10 STM, `1.65x` light DMG, beats standing `BLOCK`, knocks down), `HEAVY` (11f/8f/18f, 16 STM, wall-bounce), `ANTI_AIR_LAUNCHER` (`upHeld` + Special; 5f/9f/15f, 22 STM, `heavyDamage * 0.92f`, `vy = 0.21f`, jump-cancelable on hit).
  - Airborne: `AIR_LIGHT` (4f/6f/8f, 6 STM, `1.0x`) → `AIR_HEAVY` (9f/8f/12f, 14 STM, `0.90x`) → `AIR_SPECIAL` (8f/14f/14f, 28 STM, `0.85x` melee / `0.82x` proj; once per jump via `airSpecialUsed`).
  - Specials, EX & Projectile Clashes: `SPECIAL` (9f/14f/16f, 32 STM) and `EX_SPECIAL` (6f/15f/13f, 18 STM + `35f` meter cost; `1.28x` damage, golden afterimage trails, enhanced projectile speed/radius, armor/guard crush). Opposing projectiles collide mid-air in `updateProjectiles()`: equal-tier shots mutually burst (`"CLASH!"`, `SfxType.CLASH`, shockwave), while EX/beam shots pierce standard orbs (`"EX PIERCE!"`).
  - Defense, Wakeup & Burst Breaker: `BLOCK` (stand or crouch via `crouchHeld`), `DODGE` (2f/12f/5f, 14 STM, `invulnerableFrames = 12` on frames `0..11`), `SIDESTEP` (2f/12f/4f, 12 STM, `invulnerableFrames = 10` on frames `0..9`, shifts lateral `z` lane `+/-`), `WAKEUP_ROLL` (2f/12f/4f, directional roll from late `KNOCKDOWN` with `12f` invulnerability), `AETHER_BURST` (4f/10f/12f, `50%` meter defensive combo-breaker from `HITSTUN`/`BLOCKSTUN` via `B`/`BURST` or `Block+Special`, `14f` invulnerability, 360° blowback), `GRAB` (7f/7f/17f, 12 STM, `95f` flat damage, beats `BLOCK` and swaps sides with `GRAB_THROW` camera cue; simultaneous opposing grabs trigger **Throw Tech** in `tryResolveThrowTech()` — zero damage, `"TECH!"` callout, `SfxType.CLASH`, shockwave/spark, mutual pushback into `BLOCKSTUN` with `8f` invulnerability).
  - `ULTIMATE`: Requires `ultimateMeter >= 100f`; 26f cut-in freeze (`ultimateCutInFrames`), 22f invulnerability, 55 guard drain, armor-breaks low guard (`< 35f`), deals `fighter.ultimateDamage` with knockdown and radial screen flash.
- **Guard Gauge, Perfect Parry & Counter-Hit:** Blocking drains `guardMeter`; hitting `0f` triggers `GUARD_BREAK` (72f vulnerability, `1.25x` incoming damage on both melee and projectile hits, 5f hit-stop, shatter ring VFX). Blocking within `<= 7` frames of `blockStartFrame` triggers a **Perfect Parry**: `0` chip damage, `+18` guard restored, `+16` ultimate meter, `18%` damage reflected onto melee attacker OR reflects enemy projectiles back (`reflectedOnce = true`). Hitting an opponent during attack `startupFrames` triggers a **Counter-Hit** (`COUNTER HIT!`, bonus hit-stop, extra damage/meter, tracked in `p1CounterHits`).
- **Edge Cases / Limitations:** `VERSUS` mode always pairs P1 (human) against P2 (`CombatAiBrain`) — there is no local 2P controller/split-pad input path yet.

#### 2. 10-Fighter Roster (`app/src/main/java/com/example/model/FighterCatalog.kt`)
Each fighter defines distinct health, move speed, damage values, reach, 3D `bodyScale`, `FighterSilhouette`, `SpecialStyle`, PBR `metalness`/`roughness`, RGB palettes, and `ultimateName` (default matchup is `seraph` vs `titan` on `ruined_sector`):

| ID | Name | Style | Silhouette | Signature Special (`SpecialStyle`) | HP | Speed | Reach |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `kaelen` | Kaelen | Karate | `KARATE_GI` | Thunder Palm (`THUNDER_PALM_PROJECTILE`) | 1000 | 0.088 | 1.48 |
| `mira` | Mira | Muay Thai | `MUAY_THAI` | Knee Strike Rush (`KNEE_STRIKE_RUSH` — 3-hit flurry) | 950 | 0.095 | 1.54 |
| `drax` | Drax | Wrestling | `ARMORED_WRESTLER` | Ground Slam (`GROUND_SLAM_AOE`) | 1180 | 0.072 | 1.62 |
| `sable` | Sable | Ninjutsu | `CYBER_NINJA` | Shadow Step (`SHADOW_STEP_TELEPORT` — behind foe) | 910 | 0.105 | 1.46 |
| `rook` | Rook | Boxing | `BARE_BOXER` | Haymaker (`HAYMAKER_ARMOR_BREAK` — 48 guard drain) | 1060 | 0.084 | 1.38 |
| `lyn` | Lyn | Taekwondo | `TAEKWONDO_DOBOK` | Spinning Kick Barrage (`SPINNING_KICK_BARRAGE` — 3-hit) | 940 | 0.097 | 1.66 |
| `gor` | Gor | MMA | `TRIBAL_MMA` | Guillotine Choke (`GUILLOTINE_CHOKE_GRAB` — command grab) | 1100 | 0.082 | 1.50 |
| `nyx` | Nyx | Cyber-Brawler | `MECH_BRAWLER` | Plasma Fist (`PLASMA_FIST_BEAM`) | 1020 | 0.089 | 1.58 |
| `seraph` | Seraph | Blade Android | `BLADE_ANDROID` | Aether Blade (`ENERGY_BLADE_LUNGE` — 2-hit aerial lunge, `+0.58` reach) | 930 | 0.104 | 1.68 |
| `titan` | Titan | War Machine | `WAR_MACHINE` | Piston Impact (`HYDRAULIC_OVERDRIVE` — 54 guard drain, armor break, floor crack) | 1200 | 0.071 | 1.60 |

#### 3. 13-Stage Catalog & Physics (`app/src/main/java/com/example/model/StageCatalog.kt`, `ArenaRenderer3D.kt`)
Stages configure sky gradients, exponential fog density/color, floor grid reflectivity/roughness, key/rim/ambient light RGB, instanced ambient particle systems (`maxAmbient = 140`), procedural shadow casters for all 13 themes, and `StageMechanic`:
- **Standard Physics (`-0.026f` gravity):** `ruined_sector` (Featured — `SHATTER_SPARKS` sparks & falling glass shards, `0.84` wet pavement reflectivity, jagged tilted skyscrapers, toppled rebar columns, flickering neon signs, 4 additive volumetric shafts), `neon_rooftop` (Rain), `fight_club` (Dust Flicker + flickering overhead light), `ancient_temple` (Cherry Blossom + translucent god rays), `cyber_street` (Neon Mist + animated hover-cars), `desert_ruins` (Sandstorm), `arctic_base` (Snow + skybox aurora), `sky_dojo` (Clouds + skybox sun), `industrial_factory` (Steam Sparks + animated conveyor crates/gears), `jungle_shrine` (Fireflies + swaying trunks).
- **Environmental Hazards / Altered Gravity (toggleable via `stageHazardsEnabled`):**
  - `volcanic_forge`: `EDGE_HEAT` — deals `18 DMG/s` (`0.3 DMG/frame` down to `1f` HP) when `abs(x) > 5.35f` with ember sparks.
  - `space_station`: `LOW_GRAVITY` (`-0.019f` gravity) + orbiting Earth sphere + starfield skybox.
  - `final_throne`: `LOW_GRAVITY` (`-0.021f` Void Drift) + floating cosmic monolith shards & dais ring (Arcade Final Boss stage).

#### 4. 3D Rendering & Visual Styles (`app/src/main/java/com/example/gl/*`)
- **Geometry (`MeshPrimitives.kt`):** Procedurally constructs `box`, `torsoArmor` (10-sided V-taper torso), `limb` (10-sided tapered cylinder), `sculptedHead` (cranium + brow ridge + angular jawline), `shoulderPauldron`, `sphere` (16x12), `cylinder` (16), `cone` (12), `ring` (torus), `slashArc` (crescent ribbon), `floorPlane`, `wireBox` (`GL_LINES`), and `fullscreenQuad`.
- **Articulated Fighters & Pose Blending (`FighterRenderer3D.kt`, `FighterPoseSolver.kt`):** Renders pelvis, V-taper torso, sculpted head (`headYaw`), accessories (belts/scarves/shoulder pauldrons/katana/visors/horns), 3-segment articulated arms (upper arm, forearm, wrist/fist), 3-segment articulated legs (thigh, shin, ankle/foot), archetype-specific `IDLE` stances, `WAKEUP_ROLL`/`AETHER_BURST` animations, guard/break/ultimate/burst rings, afterimage `trailSamples`, and additive `slashArc` ribbons. `solveBlendedPose()` interpolates from `prevAction` at `prevActionFrame` over `blendFrames` to avoid mid-swing cancel snaps.
- **Multi-Pass Pipeline (`CombatGLSurfaceView.kt`, `ShaderProgram.kt`):**
  - **Pass 0 (`ShadowDepthShader`):** Renders stage casters (all 13 themes) and both fighters into `ShadowMapTarget` (`1024`/`768`/`512` px by `GraphicsQuality`), reusing the single per-frame `previewState` / `previewSpinAngle` across Passes 0–2 on `CharacterTurntable`.
  - **Pass 1 (`SkyboxShader` + `MainPbrShader` + `OutlineShader`):** Linearizes sRGB material albedos (`srgbToLinear`) before PBR/Cel/Neon lighting, draws procedural skybox (with subtle drifting cloud wisps & horizon haze for the 6 default `uThemeMode == 0` stages), planar mirrored floor reflections (`floorReflectivity > 0.45f`), 2x2 PCF shadowed stage & fighters (fabric weave `1`, floor grid `2` with radial horizon distance fade `smoothstep(7.0, 15.5, radialDist)`, subtle inner ring at `1.15`, and tinted wall-bounce corner lines at `|x| = 6.35`, metal armor `3`, energy `4`, slash gradient `5`, contact shadow `7`, skin subsurface scattering), analytical sky IBL, up to 2 dynamic point lights (`pLight0`/`pLight1` from projectiles, hot white-gold + fighter-hue hit-spark bursts, active EX/Ultimate/parry/`AETHER_BURST` cyan auras, and `CharacterTurntable` fighter-energy orbiting accent lighting), exponential fog, and optional inverted-hull outlines (`CEL_ANIME`). Encodes HDR color into `GL_RGBA16F` (`hdrEncodeScale = 1.0`) or `GL_RGBA8` fallback (`0.5`). Tracks `lastMatchFrameSeen` to clear transient floor cracks/spark lights on Round-1 rematch as well as new-round `INTRO` and scene-mode switches. Uses reusable scratch buffers (`scratchClipVec4`, `scratchProj2`, `queuedTextScratch`) to project `CombatVfxType.FLOATING_TEXT` without per-frame `Pair`/`FloatArray` allocations, frames `MenuShowcase` right of the `MAIN_MENU` action rail (`x = -1.25f`), orbits a low-angle hero camera during `VICTORY` (`sin(totalTimeSec * 0.65f) * 14f`), and applies impact FOV punch plus snap shake on `"WALL BOUNCE!"` and `"TECH!"`.
  - **Pass 2 (`emissiveTarget` at half-res):** Re-renders transient shockwaves/floor cracks, emissive rings (including expanding cyan `AETHER_BURST` ring), yaw-aligned slash ribbons (including Character Select turntable move previews), projectiles, and instanced billboard particles/sparks (`ArenaRenderer3D.updateAndDrawParticles` via `glDrawArraysInstanced`).
  - **Pass 3 (`BloomBlurShader`):** 5-tap separable horizontal (`blurTargetA`) and vertical (`blurTargetB`) Gaussian blur.
  - **Pass 4 (`BloomCompositeShader`):** Combines decoded HDR `sceneTarget` + `blurB * styleBloom`, applies subtle edge vignette, calibrated ACES Filmic tone mapping (`exposure = 1.18` PBR / `1.24` Cel / `1.26` Neon), post-FX chromatic pulse (`uPostFxPulseLoc`), and gamma `1/2.2` sRGB output.
  - **Pass 5 (`DebugBoxShader`):** In `TRAINING` when `trainingShowHitboxes == true`, renders un-tonemapped 3D wireframe + translucent boxes (`HURTBOX` green, `HITBOX` red, `STARTUP` gold, `INVULNERABLE` cyan, `THROW` magenta).

#### 5. Procedural Audio (`app/src/main/java/com/example/audio/CombatAudioEngine.kt`)
- Pre-synthesizes and caches 16 `SfxType` PCM-16 WAV files (`v1_<type>.wav`, skipping re-synthesis when the cached file length matches `expectedBytes`) into `cacheDir/sfx_bank` on `Dispatchers.IO`, loading them into a 10-stream `SoundPool` (`UI_CLICK`, `WHOOSH_LIGHT`, `WHOOSH_HEAVY`, `HIT_LIGHT`, `HIT_HEAVY`, `BLOCK`, `PERFECT_BLOCK`, `SPECIAL`, `EX_BURST`, `COUNTER_HIT`, `SIDESTEP`, `CLASH`, `ULTIMATE`, `KO_BOOM`, `VICTORY_STING`, `DEFEAT_STING`) with `0.94f..1.06f` pitch variation on `HIT_LIGHT`, `HIT_HEAVY`, `WHOOSH_LIGHT`, `WHOOSH_HEAVY`, `BLOCK`, and `SIDESTEP`. Volumes are clamped to `0f..1f` and `musicPlaying`/`ttsReady` are `@Volatile`.
- Streams a dynamic looping 120 BPM 4-bar `Am -> F -> G -> E7` bass + lead arpeggio + kick/snare/hat track via `AudioTrack(MODE_STREAM)` using phase accumulators (`bassPhase`, `leadPhase`, `kickPhase`, `snarePhase`) for click-free, drift-free playback whose intensity scales with low-health / active combat (`musicIntensity`), with an `80ms` idle skip when `rawVol <= 0.01f`, job cancellation/scope-active guards on `startCombatMusic()`, and `scope.cancel()` + TTS reset in `release()`.
- Calls Android `TextToSpeech` (US English, `0.86f` pitch, `1.06f` rate) for `Training`, `Round N`, `Final Round`, `Fight!`, `Guard Break!`, `Counter!`, `Perfect!`, `K.O.!`, `Time Over!`, `You Win!`, `Defeat!`, and `ultimateName` callouts when `announcerEnabled` is true. `TextToSpeech` construction is deferred by `400ms` on `Dispatchers.Main` and guarded by `@Volatile private var released` so synchronous `bindService` IPC does not block initial activity startup or race with `release()` / synchronous Robolectric callbacks.

#### 6. Gemini AI Scouting, Post-Match Fight Coach & Nano Banana 3 Art Studio (`app/src/main/java/com/example/ai/*`, `ArtStudioModal.kt`)
- **App Check Initialization (`AppCheckConfig.kt`):** `configureAppCheck(this, intent)` initializes `FirebaseApp`, installs `DebugAppCheckProviderFactory` (reading optional `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra into SharedPreferences with synchronous `.commit()`) in debug builds, or `RecaptchaAppCheckProviderFactory(R.string.recaptcha_site_key)` in release builds.
- **Pre-Match AI Scouting (`FightCoachViewModel.scoutMatchup`):** Accessible from Character Select and Stage Select (`ScoutingModalCard`). Streams a 3-bullet tactical matchup & stage gameplan.
- **Post-Match AI Fight Coach (`FightCoachViewModel.analyzeMatch` / `askFollowUp`):** Triggered automatically upon entering `PostMatchScreen`. Sends full `MatchTelemetry` (including P1/P2 breakdowns, `p1CounterHits`, `p1ExSpecialsUsed`, `p2` block/whiff/special counts, and prior rematch baseline) to a streaming Gemini chat session constrained to 3 sections (`Match Verdict & Habit Read`, `Matchup Adjustments`, `Next-Match Drill`), alongside 3 contextual quick-prompt pills (`coach_quick_pill_0..2`). Chat history is clamped via `clampHistory()` to the initial telemetry turn + the newest 6 follow-up pairs (`MAX_HISTORY_ITEMS = 14`).
- **Coach Model & Fallback Strategy:** Primary model `"gemini-4-carbon"` with `ThinkingLevel.HIGH` (`35s` timeout); automatically falls back to `"gemini-3.5-flash-lite"` with `ThinkingLevel.MINIMAL` (`25s` timeout) on timeout or transient HTTP/server errors (`429`, `503`, `504`, `RequestTimeoutException`, `QuotaExceededException`, overload phrases). Non-transient `400/401/403` and App Check failures surface directly without fallback.
- **Nano Banana 3 AI Art Studio (`ArtStudioViewModel.kt`, `ArtStudioModal.kt`, `BundledArtCatalog.kt`):** Accessible from `MAIN_MENU` (`ART STUDIO` & featured `EDIT ART`), `CHARACTER_SELECT` (`ART`), `STAGE_SELECT` (`ART`), and `POST_MATCH` (`POSTER`). Generates and conversationally edits four asset types via `ArtMode`:
  - `KEY_ART` (16:9 1K, defaults to inspecting the pre-bundled Android Clash key art with a `BUNDLED PRESET` badge; includes a one-tap `ANDROID CLASH PRESET` chip loading `ArtStylePreset.UE5_CINEMATIC` and the verbatim `FEATURED_ANDROID_CLASH_PROMPT` into a 3-line editor; saved custom PNG overrides splash, main menu, and VS banner).
  - `FIGHTER_PORTRAIT` (1:1 1K default baseline, grounded in `FighterSpec` silhouette, motif, move, and exact `#RRGGBB` outfit/trim/energy palette; inspects pre-bundled portraits for `seraph` and `titan` when no custom PNG is saved).
  - `ARENA_CONCEPT` (16:9 1K via `ImageConfig.builder().setAspectRatio(AspectRatio.LANDSCAPE_16x9).setImageSize(ImageSize.SIZE_1K).build()`, grounded in `StageSpec` details, hazard/particle, and sky/key/rim HEX palette; inspects pre-bundled backdrop for `ruined_sector`).
  - `VICTORY_POSTER` (16:9 1K, grounded in `MatchTelemetry`, `computeMatchGrade`, and `isArcadeChampion`, requesting exact typography for `"AETHER CLASH"`, headline, matchup, scoreline, max combo, damage, and grade stamp).
  - Uses primary `"gemini-nano-banana-3"` (`60s` timeout) with transient-only failover to `"gemini-nano-banana-2.1"` (`isTransientArtFailure` / `isTransientServerMessage`; never falls back on `400/401/403/404` or App Check). Never renders procedural/bundled fallback images on failure—always surfaces `ArtGenUiState.Error(message)` with Blaze billing guidance on quota/403 errors. Supports 6 `ArtStylePreset` options (including `UE5_CINEMATIC`), multimodal image-to-image editing (`editCurrentArt`), mode-specific quick-edit chips, 2-step undo, local PNG persistence under `filesDir/ai_art/` (`key_art_main.png`, `portrait_<id>.png`, `stage_<id>.png`, `poster_last.png`) with downsampled in-memory thumbnails (`1024px` key art, `256px` portraits, `512px` stage cards), preview aspect-ratio matching against the loaded `ArtGenUiState` mode, and zero-permission PNG sharing (`art_studio_share_button`) via `ArtShareHelper` (`cacheDir/shared_art/`, pruned to `<= 8` files, shared over `androidx.core.content.FileProvider` authority `${applicationId}.fileprovider`).

---

## 5. UI / UX

### Screen Inventory

| Screen (`ScreenRoute`) | File(s) | Purpose & Key Components |
| --- | --- | --- |
| `MAIN_MENU` | `MainMenuScreen.kt`, `CinematicOverlays.kt` | Cross-fading toggleable backdrop: defaults to breathing-zoom Android Clash key art (`BreathingKeyArtBackdrop` mounted inside `AnimatedVisibility` so its infinite transition stops in Live 3D mode; uses `customKeyArt` or bundled `img_clash_hero_1797428214737`, pausing GL rendering while visible) with one-tap `LIVE 3D`/`KEY ART` toggle (`menu_backdrop_toggle_button`). Left action rail (`ARCADE` + `CONTINUE ARCADE`, `VERSUS`, `TRAINING`, `SETTINGS`, `ART STUDIO` [opens `KEY_ART` preset] beside `CONTROLS`), career wins/trials badge & `ArcadeProgress`; bottom-right featured clash card (`menu_edit_key_art_button`, `menu_play_clash_button`) in key art mode, or live 3D showcase badge & cycle button in live 3D mode (with narrow-landscape gap & ellipsis guards). Full-bleed `ControlsGuideModal` overlay and transient `LaunchSplashOverlay` (1150ms zoom, tap/back-to-skip) sit above. |
| `CHARACTER_SELECT` | `CharacterSelectScreen.kt` | Left responsive P1/P2 turntable nameplate using `FighterPortraitVisual` (custom PNG → bundled Seraph/Titan portrait → procedural `FighterPortraitEmblem`), W-L-combo record & mastery star badge, special move summary, cycling `PREVIEW`, `FRAMES` & `SCOUT`; right featured 2-card row (`seraph`, `titan`, gold `NEW` pill) above 4×2 classic grid, 2-row header, 4-node Arcade Gauntlet strip, 4 stat meters, and `ScoutingModalCard` |
| `STAGE_SELECT` | `StageSelectScreen.kt` | Header matchup pill (`P1 VS P2`), 4-column `LazyVerticalGrid` featuring a full-width `ruined_sector` banner (`NEW • FEATURED` pill, bundled photorealistic backdrop) above the 4×3 classic grid (resolving `customStageArt` → bundled drawable → gradient strip), `Whatshot` hazard badges, and `RAND`, `ART`, `AI SCOUT`, and `FIGHT NOW` CTAs (launches `VsClashBannerOverlay` before `startMatch()`) |
| `COMBAT` | `CombatHudOverlay.kt`, `CombatMeterBars.kt`, `CombatControlsCluster.kt`, `TrainingHudPanels.kt`, `ControlsGuideModal.kt`, `CinematicOverlays.kt` | Preceded by transient `VsClashBannerOverlay` (1100ms spring cards, bouncy `VS`, cyan/crimson spark slash, `FEATURED CLASH` badge, animated load bar warming GL shaders for the pending matchup's P1/stage; skipped on pause restart). Cached-shape skewed bordered `FighterStatusBar`s paired with `46.dp` outer `FighterPortraitVisual` avatars (`hud_p1_portrait`, `hud_p2_portrait`) that tint crimson on low HP / guard break and gold on ultimate ready, `ComboBadge` with cumulative damage, timer/round pill & pause, announcements, `ProjectedFloatingTextLayer`, `CombatImpactCallout`, `IntroControlLegend`, `TrainingHudBar`, `TrainingInputHistoryTape`, `TrainingComboTrialCard`, `VirtualJoystick`, `CombatActionCluster` (honoring `hapticsEnabled`), Pause modal & `FrameDataSideSheet` |
| `POST_MATCH` | `PostMatchScreen.kt` | Left summary card (`VICTORY`/`DEFEAT` + grade badge, Arcade Stage Cleared / Champion banner, framed P1 vs P2 `FighterPortraitVisual` matchup strip [`post_match_p1_portrait`, `post_match_p2_portrait`] with stage name & duration, telemetry chips, `REMATCH`/`NEXT`, `DRILL`, `FIGHTERS`, `MENU`); right streaming `AI FIGHT COACH` chat thread (`POSTER` button, 3 quick-prompt pills, follow-up input) (`pauses GL rendering`) |
| `SETTINGS` | `SettingsScreen.kt` | Header with `RESET DEFAULTS` (`settings_reset_button`) and two-column card layout: Left (`AI DIFFICULTY`, `3D RENDER RESOLUTION`, `3D VISUAL STYLE`, `Stage Hazards & Gravity`, `Training Hitboxes & Hurtboxes`, `Main Menu Cinematic Backdrop` [`settings_menu_backdrop_switch`]); Right (audio sliders, announcer, `Haptic Feedback` [`settings_haptics_switch`], dodge button, HUD scale/opacity, keyboard cheat-sheet) (`pauses GL rendering`) |

### Design System Tokens (`Color.kt`, `Theme.kt`, `Type.kt`)
- **Color Palette:**
  - Backgrounds/Surfaces: `ObsidianVoid` (`#07090F`), `ObsidianSurface` (`#101524`), `ObsidianElevated` (`#182036`), `ObsidianOutline` (`#2B3759`)
  - Accents: `AetherCyan` (`#00E5FF`), `AetherCyanDark` (`#0097B2`), `SkyGuard` (`#38BDF8`), `CrimsonStrike` (`#FF2A55`), `CrimsonDark` (`#9E1130`), `SolarGold` (`#FFB800`), `EmeraldGuard` (`#00E676`), `VioletPlasma` (`#A855F7`)
  - Typography colors: `TextPrimary` (`#F4F7FF`), `TextSecondary` (`#9AA8C7`), `TextMuted` (`#63708F`)
- **Typography:**
  - `OrbitronFontFamily` (`res/font/orbitron.ttf`): `displayLarge` (`36.sp`), `displayMedium` (`26.sp`), `headlineMedium` (`20.sp`), `titleLarge` (`16.sp`), `labelLarge` (`12.sp`)
  - `PlusJakartaFontFamily` (`res/font/plus_jakarta_sans.ttf`): `titleMedium` (`14.sp`), `bodyLarge` (`15.sp`), `bodyMedium` (`13.sp`), `labelSmall` (`11.sp`)
- **Spacing, Accessibility & Responsiveness:**
  - All screens apply `WindowInsets.safeDrawing` padding; `MainActivity` enables edge-to-edge with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`.
  - Interactive buttons, chips, and icon controls (`diff_*`, `slot_*`, `training_hitboxes_toggle`, `training_preset_*`, `coach_quick_pill_*`, `hud_pause_button`, `menu_controls_button`, `menu_cycle_showcase_button`, `char_select_preview_button`, `pause_controls_button`, `btn_burst`, `btn_sidestep_*`, `btn_dodge`, `btn_ultimate`, etc.) enforce >= `48.dp` touch targets (`defaultMinSize` / `size` + `minimumInteractiveComponentSize()`), `Modifier.testTag(...)` identifiers, and `Role.Button` accessibility semantics on pointer-down controls.
  - **Input Support:** Multi-pointer touch (cancel-safe `try/finally` `awaitEachGesture` on joystick and `HoldActionButton`, zero-latency `awaitFirstDown` triggers + `LocalHapticFeedback` on `SidestepChip` and `ArcadeActionButton`) + hardware keyboard mapping (`A`/`D`/Left/Right move, `S`/Down crouch/sweep, `W`/Up/`Space` jump & anti-air, `Q`/`Z` step-in, `E`/`C` step-out, `Shift` dodge, `Shift+Up`/`Shift+Down` sidestep, `J` light, `K` heavy, `L` special, `R` EX special, `B` Aether Burst, `I` block, `O` grab, `U` ultimate, `Esc` pause, `Tab` Training lab quick-reset). One-shot `KeyDown` inputs filter auto-repeat via `nativeKeyEvent.repeatCount == 0`, gameplay keys are blocked while paused, and keyboard/live input flags reset on route leave, pause, and `Lifecycle.Event.ON_PAUSE`.
  - **Animations:** `rememberInfiniteTransition` pulse on `ULTIMATE`, `BURST`, `EX`, & round announcement banner, `AnimatedVisibility` slide-in/out for `FrameDataSideSheet` and `CombatImpactCallout`, `ProjectedFloatingTextLayer` pop-and-fade animations, and 60Hz trailing health bar decay.

---

## 6. Data & State

### Core Data Models (`app/src/main/java/com/example/model/CombatModels.kt`, `FighterCatalog.kt`, `StageCatalog.kt`)
- **`FighterSpec` & `StageSpec`:** Full roster (`10` fighters) and stage (`13` stages) metadata, PBR parameters, and `StageMechanic` hazards/gravity.
- **`FighterState`:** Position/velocity (`x`, `y`, `z`, `vx`, `vy`, `vz`, `facing`), `health`, `trailingHealth`, `stamina` (`0..100`), `guardMeter` (`0..100`), `guardCooldownFrames`, `ultimateMeter` (`0..100`; `isExReady >= 35f`, `isUltimateReady >= 100f`), `action`, `prevAction`, `prevActionFrame`, `blendFrames`, `actionFrame`, `hitConnectedThisAction`, `hitsLandedThisAction`, `airSpecialUsed`, `juggleHits`, `comboCount`, `comboDamage`, `comboResetTimer`, `blockStartFrame`, `perfectBlockFlashFrames`, `counterHitFrames`, `recoilPitch`, `trailSamples`, `roundsWon`, `isGrounded`, `invulnerableFrames`, `auraPulse`.
- **`CombatSnapshot`:** Full match snapshot including `projectiles`, `cameraShake`, `cameraCue` / `cameraCueFrames` / `cameraFocusX`, `introProgress`, `screenFlashFrames` / `screenFlashColorRgb`, `postFxPulse`, `ultimateCutInFrames`, `koSlowMoFrames`, `calloutText`, `inputHistory`, `comboTrial`, `debugBoxes`, and `lastTelemetry` (uses identity `equals`/`hashCode` so every tick emits).
- **`MatchTelemetry`:** Tracks P1 stats (`damageDealt`, `maxCombo`, `lightHits`, `heavyHits`, `specialsUsed/Hit`, `grabsLanded`, `ultimatesUsed`, `blocksSucceeded`, `perfectBlocks`, `whiffedAttacks`, `p1CounterHits`, `p1ExSpecialsUsed`, `timeBonus`) alongside P2 opponent habits (`p2LightHits`, `p2HeavyHits`, `p2SpecialsUsed/Hit`, `p2BlocksSucceeded`, `p2WhiffedAttacks`).
- **`GameSettings`, `FighterRecord`, `ArcadeProgress`:** Settings (including `menuCinematicBackdrop: Boolean = true` and `hapticsEnabled: Boolean = true`), per-fighter W/L/max-combo stats, and persisted Arcade stage/streak/score/bestScore/championCleared/`fighterId` (`ARCADE_FIGHTER_ID`) state.

### Storage (`app/src/main/java/com/example/data/PlayerPrefsRepository.kt`, `ArtStudioViewModel.kt`, `ArtShareHelper.kt`)
- Uses Jetpack Preferences DataStore (`preferencesDataStore(name = "aether_clash_prefs")`) with defensive enum `valueOf` parsing (`runCatching { ... }.getOrNull()`).
- Custom AI-generated PNG artwork is stored locally in app-private storage under `filesDir/ai_art/` (`key_art_main.png`, `portrait_<fighterId>.png`, `stage_<stageId>.png`, `poster_last.png`), and shared exports are staged transiently in `cacheDir/shared_art/` (pruned to `<= 8` files) and exposed through `res/xml/file_paths.xml` + `FileProvider` with zero external storage permissions required.
- Backup/extraction rules (`res/xml/data_extraction_rules.xml`) include `sharedpref` and `datastore/` for cloud backup and device transfer; `res/xml/backup_rules.xml` is the template legacy rule file.

### ViewModels & Flows
- **`GameViewModel`:** Exposes `route`, `settingsReturnRoute`, `gameMode`, `settings`, `fighterRecords` (`SharingStarted.Eagerly`), `arcadeProgress` (`SharingStarted.Eagerly`), `lastCompletedArcadeScore`, `lastCompletedArcadeStreak`, `selectedP1` (default `seraph`), `selectedP2` (default `titan`), `selectedStage` (default `ruined_sector`), `arcadeStageIndex`, `trainingDummyPreset`, `combatSnapshot`, `lastTelemetry`, `sparkEvents: SharedFlow<HitSparkEvent>`, and `vfxEvents: SharedFlow<CombatVfxEvent>`. Live inputs are stored in `@Volatile` fields and consumed once per fixed-step tick.
- **`FightCoachViewModel`:** Exposes `uiState: StateFlow<CoachUiState>` (`Idle`, `Loading`, `Streaming`, `Success`, `Error`) and `scoutingState: StateFlow<ScoutingUiState>`. Uses `Firebase.ai.generativeModel(...)` authenticated via App Check (no user login, no Firestore, no `GEMINI_API_KEY`).
- **`ArtStudioViewModel`:** Exposes `uiState: StateFlow<ArtGenUiState>` (`Idle`, `Loading`, `Success` [w/ `isBundledPreset`], `Error`), `customKeyArt: StateFlow<Bitmap?>`, `fighterPortraits: StateFlow<Map<String, Bitmap>>`, `stageArt: StateFlow<Map<String, Bitmap>>`, and `statusBanner: StateFlow<String?>`. Uses `Firebase.ai.generativeModel("gemini-nano-banana-3", ...)` (fallback `"gemini-nano-banana-2.1"`) authenticated via App Check.

### Manifest Permissions & Hardware Features (`app/src/main/AndroidManifest.xml`)
- `<uses-permission android:name="android.permission.INTERNET" />` (normal install-time permission for Firebase AI Logic & App Check).
- `<uses-feature android:glEsVersion="0x00030000" android:required="true" />`.
- No dangerous runtime permissions (`CAMERA`, `RECORD_AUDIO`, `LOCATION`, etc.) are declared or requested.

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- JDK 11+ (project `compileOptions` targets Java 11; AGP 9.1.1 / Gradle toolchain configured).
- Android SDK with `compileSdk 36` (`minorApiLevel = 1`) and `ANDROID_SDK_ROOT` set (do **not** create `local.properties`).
- For live Gemini AI Coach / Scouting and Nano Banana 3 Art Studio calls: valid Firebase project (`app/google-services.json`) with Firebase AI Logic & App Check enabled (`recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml` for release; debug token optional via intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN` for debug). Runtime image generation (`gemini-nano-banana-3`) requires the Firebase project to be on the **Blaze** pay-as-you-go plan.

### Build & Verify
```bash
# Compile debug APK and verify Compose, Kotlin, resources, and manifest
./gradlew assembleDebug
```
*(In AI Studio Build, `compile_applet` wraps the Gradle build.)*

### Run Unit & Robolectric Tests (Offline Container Command)
There are **56** tests across 4 test classes (`CombatEngineTest` [33], `CombatArchitectureBoundaryTest` [2], `ExampleRobolectricTest` [15], `ArtStudioPromptTest` [6]):
```bash
# Run full JVM + Robolectric test suite using pre-cached offline dependencies
JAVA_TOOL_OPTIONS="-Dmaven.repo.local=/home/appuser/.m2/repository -Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7" \
  ./gradlew :app:testDebugUnitTest --rerun-tasks
```
*Note: Instrumented tests (`androidTest`) require an emulator/ADB and are unused/unsupported in this headless build environment.*

### Packaging & Deployment (`app/build.gradle.kts`)
- **Debug:** Signed with `${rootDir}/debug.keystore` (`debugConfig`).
- **Release:** Signed with `KEYSTORE_PATH` (fallback `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD` env vars (`release`). `isMinifyEnabled = false`, `isCrunchPngs = false`, `dependenciesInfo.includeInApk = false`.
- **Do not alter** `signingConfigs`, `debug.keystore.base64`, or remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`.

---

## 8. Conventions & Code Style

- **Packages:** Feature-layer grouping under `com.example`:
  - `ai/` — Firebase App Check, Gemini Coach, Nano Banana 3 Art Studio ViewModel, bundled art catalog & `FileProvider` share helper (`AppCheckConfig.kt`, `FightCoachViewModel.kt`, `ArtStudioViewModel.kt`, `BundledArtCatalog.kt`, `ArtShareHelper.kt`)
  - `audio/` — `SoundPool` WAV bank, dynamic `AudioTrack` music loop & deferred TTS (`CombatAudioEngine.kt`)
  - `data/` — Preferences DataStore (`PlayerPrefsRepository.kt`)
  - `engine/` — Pure-Kotlin deterministic combat engine, 6f input buffer, AI brain (`CombatEngine.kt`, `CombatInputBuffer.kt`, `CombatAiBrain.kt`)
  - `gl/` — `TextureView` OpenGL ES 3.0 host, `EGL14` thread (`GlTextureThread.kt`), shaders, meshes, pose solver, fighter & arena renderers
  - `model/` — Immutable specs, enums, `CombatFrameDataCatalog`, `ComboTrialsCatalog`, state snapshots (`CombatModels.kt`, `FighterCatalog.kt`, `StageCatalog.kt`)
  - `ui/components/`, `ui/screens/`, `ui/theme/` — Modular Jetpack Compose HUD, menus & Material 3 theme
  - `viewmodel/` — Central game state & fixed-step 60Hz loop (`GameViewModel.kt`)
- **Formatting & Naming:** `kotlin.code.style=official` (4-space indentation). Enum classes use `UPPER_SNAKE_CASE` entries; Compose UI interactive elements carry `snake_case` `Modifier.testTag(...)` strings (e.g., `menu_arcade_button`, `btn_light`, `btn_ex_special`, `btn_sidestep_in`, `hud_pause_button`, `coach_quick_pill_0`, `coach_followup_send_button`).
- **Equality Optimization:** `FighterSpec`, `StageSpec`, `ProjectileState`, `HitSparkEvent`, and `CombatVfxEvent` override `equals`/`hashCode` by `id` (skipping array deep equality), while `CombatSnapshot` uses referential equality (`other === this`) so StateFlow emits every simulation frame even if structural fields match.
- **Git Status:** No `.git` directory is present in the workspace root (`⚠️ UNCLEAR — verify` branch/commit conventions if initializing Git later).

---

## 9. Known Issues, TODOs & Tech Debt

- **TODO / FIXME / HACK Comments:** Grep across `app/src/` and `gradle/` found **0** matches.
- **Large Simulation & Renderer Files (`CombatEngine.kt`: 2,047 lines; `FighterRenderer3D.kt`: 1,402 lines):** Although input buffering, AI brain, and pose solving were extracted into `CombatInputBuffer.kt`, `CombatAiBrain.kt`, and `FighterPoseSolver.kt`, `CombatEngine.kt` and `FighterRenderer3D.kt` remain above 1,000 lines and would benefit from further splitting (e.g., `CombatHitResolver`, `ProjectileUpdater`, and `FighterAccessoryRenderer`).
- **Single-Player Only in `VERSUS` Mode:** `GameViewModel` only exposes a single live `PlayerInputState` stream; `CombatEngine` drives P2 exclusively via `CombatAiBrain` in `ARCADE` and `VERSUS`.
- **Minor Code / Template Cleanups:**
  - `gradle/libs.versions.toml` and `app/build.gradle.kts` retain commented-out unused dependency blocks, and `app/src/main/res/xml/backup_rules.xml` is an unused template sample for API <=30.

---

## 10. Open Areas for Improvement

### New Features
1. **Local Controller / Pass-and-Play 2P Versus Mode:** Add an optional P2 input source in `GameViewModel` and hardware `InputDevice` / gamepad routing in `MainActivity.kt` so two players can battle locally in `VERSUS` without `CombatAiBrain`.
2. **Match Replay Serialization & Ghost Playback:** Record compacted frame-by-frame `PlayerInputState` + RNG seed (using `kotlinx.serialization`) so players can watch replays or let the AI Coach jump to specific blunder timestamps.
3. **Survival / Time Attack Modes & Stage-Specific Interactables:** Add an endless Survival ladder with partial round-to-round HP carry-over and interactive stage props (breakable pillars or bounce walls).

### Existing-Feature Enhancements
4. **Expanded Fighter-Specific Combo Trials & Frame-Advantage Practice:** Expand `ComboTrialsCatalog` beyond 3 templates per fighter with fighter-specific optimal juggle, wall-bounce, and sidestep-punish routes, plus a live on-hit/on-block frame-advantage (`+2f` / `-4f`) badge in `TrainingHudBar`.
5. **Beam-vs-Beam Clash Struggle Mini-Game:** Extend projectile clashes so colliding beams enter a brief 30-frame button-mash struggle before bursting instead of resolving instantaneously.
6. **Remappable Touch Layout & Left-Handed Controls:** Add drag-to-reposition presets and a mirrored/left-handed layout option for `VirtualJoystick` and `CombatActionCluster` in `GameSettings` / `SettingsScreen.kt` to fit different screen aspect ratios and grips.

### UI & Graphics Polish
7. **Dynamic Music Crossfading & Archetype Victory Cameras:** Crossfade a low-intensity ambient menu theme into the 120 BPM combat loop and vary victory camera orbit angles and poses per fighter archetype.
8. **Save Artwork Directly to Device Gallery & Quick-Mute Toggle:** Add a zero-permission `MediaStore.Images` "Save to Photos" action alongside `FileProvider` sharing in `ArtStudioModal.kt` and a one-tap audio mute toggle inside `PauseModalOverlay`.

### Code Quality & Architecture
9. **Split `CombatEngine.kt` and `FighterRenderer3D.kt` Below 500 Lines:** Extract `CombatHitResolver` / `ProjectileSimulation` from `CombatEngine.kt` and `FighterAccessoryRenderer` from `FighterRenderer3D.kt` while keeping `CombatArchitectureBoundaryTest` green.
10. **Add Robolectric Compose UI Coverage:** Add Robolectric Compose UI tests verifying `FrameDataSideSheet` rendering against `CombatFrameDataCatalog`, `ControlsGuideModal`, `CharacterSelectScreen` Arcade Gauntlet strip, and `VirtualJoystick` dead-zone dodge.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
| --- | --- |
| Fighter stats, colors, specials, ultimates | `app/src/main/java/com/example/model/FighterCatalog.kt` |
| Arena colors, sky/fog, physics gravity, edge hazards | `app/src/main/java/com/example/model/StageCatalog.kt` & `ArenaRenderer3D.kt` |
| Move frame data, EX/sweep multipliers, combo trials | `CombatFrameDataCatalog` & `ComboTrialsCatalog` in `app/src/main/java/com/example/model/CombatModels.kt` |
| Hit detection, sidesteps, EX, parries, juggles | `app/src/main/java/com/example/engine/CombatEngine.kt` |
| 6-frame input buffering & CPU AI difficulty/dummy logic | `CombatInputBuffer.kt` & `CombatAiBrain.kt` in `app/src/main/java/com/example/engine/` |
| 3D fighter body proportions, poses, trails, slash ribbons | `FighterRenderer3D.kt`, `FighterPoseSolver.kt` & `MeshPrimitives.kt` in `app/src/main/java/com/example/gl/` |
| GLSL PBR/Cel/Neon shaders, shadows, point lights, bloom, EGL thread | `ShaderProgram.kt`, `CombatGLSurfaceView.kt` & `GlTextureThread.kt` in `app/src/main/java/com/example/gl/` |
| Screen routing, keyboard/sidestep controls, GL lifecycle | `app/src/main/java/com/example/MainActivity.kt` & `GameViewModel.kt` |
| Combat HUD, meters, joystick, action cluster, training panels | `app/src/main/java/com/example/ui/screens/CombatHudOverlay.kt` & `app/src/main/java/com/example/ui/components/*.kt` |
| Menus, character/stage grids, settings UI | `MainMenuScreen.kt`, `CharacterSelectScreen.kt`, `StageSelectScreen.kt`, `SettingsScreen.kt` |
| Post-match summary, telemetry chips & AI Coach chat UI | `app/src/main/java/com/example/ui/screens/PostMatchScreen.kt` |
| Gemini models, thinking levels, prompts, fallback, history clamp | `app/src/main/java/com/example/ai/FightCoachViewModel.kt` & `AppCheckConfig.kt` |
| Nano Banana 3 image generation/editing, sharing & Art Studio modal | `app/src/main/java/com/example/ai/ArtStudioViewModel.kt`, `ArtShareHelper.kt`, `BundledArtCatalog.kt` & `ArtStudioModal.kt` |
| Launch splash, VS clash banner & portrait fallback resolver | `app/src/main/java/com/example/ui/components/CinematicOverlays.kt` |
| `SoundPool` WAV SFX, 120 BPM music stream, TTS announcer | `app/src/main/java/com/example/audio/CombatAudioEngine.kt` |
| Saved settings, fighter W/L records, arcade run progress | `app/src/main/java/com/example/data/PlayerPrefsRepository.kt` |
| Colors, typography, Material 3 theme, window theme | `app/src/main/java/com/example/ui/theme/*.kt` & `app/src/main/res/values/themes.xml` |
| Unit, architecture boundary & Robolectric tests | `app/src/test/java/com/example/*.kt` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
