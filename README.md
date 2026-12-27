<div align="center">

<img src="app/src/main/res/drawable/aether_clash_icon_radiant_1798367953922.jpg" alt="Aether Clash App Icon" width="144" />

# Aether Clash

**Native Android 3D 1v1 Fighting Game • OpenGL ES 3.0 PBR • Jetpack Compose Material 3 • Firebase AI Logic**

[![Platform](https://img.shields.io/badge/Platform-Android_7.0+_(API_24–36)-00E5FF?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin_2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_M3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Graphics](https://img.shields.io/badge/Renderer-OpenGL_ES_3.0_PBR-FF2A55?style=flat-square)](https://www.khronos.org/opengles/)
[![Backend](https://img.shields.io/badge/AI_%26_Cloud-Firebase_AI_Logic_%7C_Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black)](https://firebase.google.com)
[![Tests](https://img.shields.io/badge/Tests-28_JVM_%26_Robolectric_Suites-10B981?style=flat-square)](#testing-suite-matrix)

<br />

<img src="docs/screenshots/combat_hud.jpg" alt="Aether Clash Live 3D Combat Preview" width="100%" />

</div>

---

## Table of Contents

1. [Overview](#overview)
2. [App Screenshots & UI Previews](#app-screenshots--ui-previews)
   - [Full-Screen UI Previews](#full-screen-ui-previews)
   - [Mode Banners & Hero Key Art](#mode-banners--hero-key-art)
   - [VS Screen Backdrop](#vs-screen-backdrop)
   - [App Icon & Adaptive Launcher Identity](#app-icon--adaptive-launcher-identity)
3. [Fighter Roster (10 Unique Fighters)](#fighter-roster-10-unique-fighters)
4. [3D Arenas & Stage Mechanics (13 Stages)](#3d-arenas--stage-mechanics-13-stages)
5. [Game Modes & Progression Systems](#game-modes--progression-systems)
6. [Complete 20-Floor Challenge Tower Guide](#complete-20-floor-challenge-tower-guide)
7. [Combat Mechanics, Frame Data & Controls](#combat-mechanics-frame-data--controls)
   - [Official Action Frame Data Table](#official-action-frame-data-table)
   - [Training Lab Dummy Presets (11 Presets)](#training-lab-dummy-presets-11-presets)
   - [Touch Controls & Freeform Layout Editor](#touch-controls--freeform-layout-editor)
   - [Keyboard & Gamepad Bindings](#keyboard--gamepad-bindings)
8. [3D Rendering Engine, Visual Styles & Performance](#3d-rendering-engine-visual-styles--performance)
9. [Architecture & Data Flow](#architecture--data-flow)
10. [AI, Cloud & Audio Integrations](#ai-cloud--audio-integrations)
11. [All Screens & UI Surfaces](#all-screens--ui-surfaces)
12. [Project Structure](#project-structure)
13. [Tech Stack & Key Dependencies](#tech-stack--key-dependencies)
14. [Testing Suite Matrix](#testing-suite-matrix)
15. [Build, Run & Capture Live Device Screenshots](#build-run--capture-live-device-screenshots)
16. [Security & Firebase Notes](#security--firebase-notes)

---

## Overview

**Aether Clash** is a native Android 3D 1v1 fighting game built with **Kotlin**, **Jetpack Compose (Material 3)**, and a custom **OpenGL ES 3.0 PBR rendering pipeline**.

It pairs deterministic 60 Hz arcade combat (startup/active/recovery frame data, hitstop, cancels, 3D sidesteps, parries, EX specials, Aether Bursts, guard breaks, and cinematic Ultimates) with deep progression (**20-Floor Challenge Tower**, **8-Fighter Tournament Bracket**, **Arcade**, **Survival**, **Replay Theater**, **Career & Codex Hub**), local 2-player duels, customizable touch/keyboard/gamepad controls, procedural combat audio, optional **Firebase Auth + Firestore** cloud sync, and Gemini-powered features via **Firebase AI Logic** (**AI Fight Coach**, **Matchup Scout**, and **AI Art Studio**).

---

## App Screenshots & UI Previews

> **Honesty note:** The cloud build environment does not have an attached Android Emulator or ADB for raw `screencap` captures. The **4 full-screen landscape UI previews** in `docs/screenshots/` are **illustrated UI concept previews** generated to depict the app's actual Material 3 dark esports layout (minor sample labels inside the generated artwork may differ from live runtime strings such as fighter names and AI Coach output). The **31 bundled asset images** below them are the **exact high-resolution in-app drawables** shipped inside `app/src/main/res/drawable/`. See [Build, Run & Capture Live Device Screenshots](#build-run--capture-live-device-screenshots) to swap in raw device captures anytime.

### Full-Screen UI Previews

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/main_menu.jpg" alt="Main Menu UI Preview" width="100%" /><br />
      <strong>Main Menu & Live 3D Showcase</strong><br />
      <sub>Grouped 3-zone <code>NavigationRail</code>, full-bleed key art backdrop, floating 3D fighter turntable card with <code>PWR/SPD/RCH</code> micro-bars, and quick-play mode tiles.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/combat_hud.jpg" alt="Live 3D Combat HUD Preview" width="100%" /><br />
      <strong>Live 3D Combat & Minimal HUD</strong><br />
      <sub>Skewed P1/P2 health bars with top glass sheen, stamina/EX/guard meters, counter-rotating energy halo rings on clash/EX/Ult, translucent joystick with cardinal ticks, and circular touch controls.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/character_select.jpg" alt="Character Select UI Preview" width="100%" /><br />
      <strong>Character Select & Move Inspector</strong><br />
      <sub>Interactive 3D turntable, archetype chip, trial progress badge, signature special + <code>ULTIMATE</code> badge, 10-fighter portrait grid, and quick <code>PREVIEW</code> / <code>FRAMES</code> / <code>SCOUT</code> actions.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/post_match_coach.jpg" alt="Post-Match AI Fight Coach UI Preview" width="100%" /><br />
      <strong>Post-Match Analytics & AI Fight Coach</strong><br />
      <sub>Two-pane summary with <code>S/A/B/C</code> grade badge, dynamic playstyle tag (e.g., <code>PARRY MASTER</code>), compact 3×2 combat stat matrix, Mastery XP bar, streaming Gemini Fight Coach, and quick-prompt pills.</sub>
    </td>
  </tr>
</table>

### Mode Banners & Hero Key Art

| **Hero Key Art — Main Menu** | **Challenge Tower Spire — Tower & Career Hub** |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_clash_hero_1797428214737.jpg" alt="Main Menu Hero Key Art" width="100%" /> | <img src="app/src/main/res/drawable/img_banner_tower_spire_1798368804403.jpg" alt="Challenge Tower Spire Banner" width="100%" /> |
| Primary key art loaded asynchronously via Coil `AsyncImage` behind the Main Menu. | Atmospheric obsidian-and-crystal spire backdrop shared by **Challenge Tower** (completion %, speedrun rank, daily bounty) and **Career & Codex** (live top snapshot strip). |

| **Tournament Mode — 8-Fighter Bracket** | **Training Lab — Frame Data & Combo Trials** |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_banner_tournament_1798016242755.jpg" alt="Tournament Mode Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_banner_training_lab_1798016241142.jpg" alt="Training Lab Banner" width="100%" /> |
| Full-screen backdrop behind the seeded elimination bracket with `QF • SF • FINAL` progress pips, best-of-final toggle, and shareable seed codes. | Dojo lab backdrop framing live hitbox/frame-advantage telemetry, dummy presets, combo trial browser, and move recording. |

### VS Screen Backdrop

<div align="center">
<img src="app/src/main/res/drawable/img_vs_clash_arena_bg_1798016241982.jpg" alt="VS Clash Screen Backdrop" width="100%" />
<p><em>Pre-match VS Clash backdrop separating Character/Stage Select from live OpenGL ES 3.0 arena combat.</em></p>
</div>

### App Icon & Adaptive Launcher Identity

| Radiant App Icon (Full-Detail Crest) | Adaptive Background | Monochrome Layer |
| :---: | :---: | :---: |
| <img src="app/src/main/res/drawable/aether_clash_icon_radiant_1798367953922.jpg" alt="Aether Clash Radiant App Icon" width="168" /> | `#F6FBFF` high-key snow-white celestial tint sampled from icon edges (`ic_launcher_background.xml`) | Custom vector crossed-blade + astrolabe ring + 8-point starburst crest (`ic_launcher_monochrome.xml`) |

---

## Fighter Roster (10 Unique Fighters)

Every fighter ships with a distinct articulated 3D silhouette, custom PBR material properties (`metalness`, `roughness`, `bodyScale`, emissive energy RGB), signature special move, Ultimate cinematic attack, win quotes, Arcade Ending, mastery XP track, and 3 combo trials.

<table>
  <tr>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_kaelen.jpg" alt="Kaelen" width="120" /><br />
      <strong>Kaelen</strong><br />
      <sub>Karate • 1000 HP</sub><br />
      <sub><code>Thunder Palm</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_mira.jpg" alt="Mira" width="120" /><br />
      <strong>Mira</strong><br />
      <sub>Muay Thai • 950 HP</sub><br />
      <sub><code>Knee Strike Rush</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_drax.jpg" alt="Drax" width="120" /><br />
      <strong>Drax</strong><br />
      <sub>Wrestling • 1180 HP</sub><br />
      <sub><code>Ground Slam</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_sable.jpg" alt="Sable" width="120" /><br />
      <strong>Sable</strong><br />
      <sub>Ninjutsu • 910 HP</sub><br />
      <sub><code>Shadow Step</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_rook.jpg" alt="Rook" width="120" /><br />
      <strong>Rook</strong><br />
      <sub>Boxing • 1060 HP</sub><br />
      <sub><code>Haymaker</code></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_lyn.jpg" alt="Lyn" width="120" /><br />
      <strong>Lyn</strong><br />
      <sub>Taekwondo • 940 HP</sub><br />
      <sub><code>Spinning Kick Barrage</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_gor.jpg" alt="Gor" width="120" /><br />
      <strong>Gor</strong><br />
      <sub>MMA • 1100 HP</sub><br />
      <sub><code>Guillotine Choke</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_nyx.jpg" alt="Nyx" width="120" /><br />
      <strong>Nyx</strong><br />
      <sub>Cyber-Brawler • 1020 HP</sub><br />
      <sub><code>Plasma Fist</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_seraph_1797428216657.jpg" alt="Seraph" width="120" /><br />
      <strong>Seraph</strong><br />
      <sub>Blade Android • 930 HP</sub><br />
      <sub><code>Aether Blade</code></sub>
    </td>
    <td align="center" width="20%">
      <img src="app/src/main/res/drawable/img_portrait_titan_1797428219631.jpg" alt="Titan" width="120" /><br />
      <strong>Titan</strong><br />
      <sub>War Machine • 1200 HP</sub><br />
      <sub><code>Piston Impact</code></sub>
    </td>
  </tr>
</table>

### Complete Fighter Stat & Damage Matrix

| Fighter | Style | HP | PWR | SPD | RCH | L / H / SP / ULT DMG | Signature Special | Ultimate Move |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- | :--- |
| **Kaelen** | Karate | 1000 | 8 | 8 | 7 | `44 / 105 / 135 / 265` | **Thunder Palm** — Electric palm projectile | *Tempest Dragon Kata* |
| **Mira** | Muay Thai | 950 | 8 | 9 | 8 | `42 / 102 / 148 / 260` | **Knee Strike Rush** — Advancing 3-hit clinch flurry | *Sovereign Tiger Barrage* |
| **Drax** | Wrestling | 1180 | 10 | 5 | 8 | `52 / 128 / 165 / 295` | **Ground Slam** — Seismic leap shockwave AoE | *Colossus Meteor Breaker* |
| **Sable** | Ninjutsu | 910 | 7 | 10 | 7 | `40 / 96 / 138 / 255` | **Shadow Step** — Phase-teleport ambush slash | *Phantom Eclipse Cross* |
| **Rook** | Boxing | 1060 | 9 | 7 | 6 | `48 / 118 / 160 / 278` | **Haymaker** — Armor-breaking hook | *Championship Overdrive* |
| **Lyn** | Taekwondo | 940 | 7 | 9 | 9 | `41 / 99 / 144 / 258` | **Spinning Kick Barrage** — Aerial crescent combo | *Azure Gale Tempest* |
| **Gor** | MMA | 1100 | 9 | 7 | 7 | `46 / 114 / 152 / 280` | **Guillotine Choke** — Guard-piercing command grab | *Apex Cage Rupture* |
| **Nyx** | Cyber-Brawler | 1020 | 9 | 8 | 9 | `44 / 110 / 150 / 274` | **Plasma Fist** — Overcharged beam blast | *Singularity Cannon* |
| **Seraph** | Blade Android | 930 | 8 | 10 | 9 | `41 / 102 / 154 / 268` | **Aether Blade** — Aerial-capable 2-hit plasma lunge | *Seraphic Nova Slash* |
| **Titan** | War Machine | 1200 | 10 | 5 | 8 | `53 / 134 / 172 / 304` | **Piston Impact** — Hydraulic guard-shatter punch | *Siege Breaker Oblivion* |

---

## 3D Arenas & Stage Mechanics (13 Stages)

All 13 arenas feature procedural 3D architecture, dynamic sky gradients, atmospheric horizon fog, instanced ambient particles, dynamic point lights, real-time shadows, and configurable hazards.

<table>
  <tr>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_neon_rooftop.jpg" alt="Neon Rooftop" width="100%" /><br />
      <strong>Neon Rooftop</strong><br />
      <sub>Rain • Helipad • Reflect 0.65</sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_fight_club.jpg" alt="Underground Fight Club" width="100%" /><br />
      <strong>Underground Fight Club</strong><br />
      <sub>Dust Flicker • Octagon Ring</sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_ancient_temple.jpg" alt="Ancient Temple" width="100%" /><br />
      <strong>Ancient Temple</strong><br />
      <sub>Cherry Blossoms • Torii Gate</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_cyber_street.jpg" alt="Cyber Street" width="100%" /><br />
      <strong>Cyber Street</strong><br />
      <sub>Neon Mist • Hover Traffic • Reflect 0.72</sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_desert_ruins.jpg" alt="Desert Ruins" width="100%" /><br />
      <strong>Desert Ruins</strong><br />
      <sub>Sandstorm • Sun Obelisk</sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_arctic_base.jpg" alt="Arctic Base" width="100%" /><br />
      <strong>Arctic Base</strong><br />
      <sub>Snow • Aurora • Reflect 0.78</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_volcanic_forge.jpg" alt="Volcanic Forge" width="100%" /><br />
      <strong>Volcanic Forge</strong><br />
      <sub>Embers • <b>Edge Heat (18 DMG/s)</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_sky_dojo.jpg" alt="Sky Dojo" width="100%" /><br />
      <strong>Sky Dojo</strong><br />
      <sub>Drifting Clouds • Sunset Halo</sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_industrial_factory.jpg" alt="Industrial Factory" width="100%" /><br />
      <strong>Industrial Factory</strong><br />
      <sub>Steam Sparks • Moving Conveyors</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_jungle_shrine.jpg" alt="Jungle Shrine" width="100%" /><br />
      <strong>Jungle Shrine</strong><br />
      <sub>Fireflies • Jade Monolith Rune</sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_space_station.jpg" alt="Space Station" width="100%" /><br />
      <strong>Space Station</strong><br />
      <sub>Zero-G Motes • <b>Low Gravity (-0.019G)</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_stage_final_throne.jpg" alt="Final Throne" width="100%" /><br />
      <strong>Final Throne</strong><br />
      <sub>Void Shards • <b>Void Drift (-0.021G)</b></sub>
    </td>
  </tr>
</table>

<div align="center">
  <img src="app/src/main/res/drawable/img_stage_ruins_1797428220663.jpg" alt="Ruined Sector" width="60%" /><br />
  <strong>Ruined Sector</strong> (Featured Default Stage)<br />
  <sub>Shatter Sparks • Wet Asphalt (Reflect 0.84) • Collapsed Neon Skyline</sub>
</div>

---

## Game Modes & Progression Systems

- **Versus (1v1 & Local 2P)** — Pick any matchup & stage with customizable rounds, timer, starting meter, damage scale, and modifiers.
- **Arcade Ladder** — 4-stage gauntlet with score, win streak, time bonus, champion banner, and fighter-specific **Arcade Endings** unlocked in the Codex.
- **Survival** — Endless waves carrying remaining HP forward, tracking best wave streak.
- **Tournament Bracket** — Seeded 8-fighter elimination bracket with shareable seed codes, best-of-final toggle, `QF • SF • FINAL` progress indicators, crowns, and champion streak tracking.
- **Challenge Tower (20 Floors)** — Escalating ladder across Classic (`F1–10`), Elite (`F11–15`), and Boss Rush (`F16–20`) tiers with 1–3★ conditions, speedrun PBs & rank, completion %, and a **Daily Tower Bounty** for bonus Mastery XP.
- **Training Lab** — Live frame-data side sheet, 11 dummy presets, input recording/playback, combo trial browser (3 per fighter), and one-tap **DRILL** directly from Post-Match.
- **Spectator / Exhibition Mode** — Watch CPU vs CPU fights with `1x`/`2x` speed toggle, live distance & meter telemetry strip, pause, and exit controls.
- **Replay Theater** — Save graded matches, filter by mode/grade/favorites, search by fighter or stage, bookmark keyframes, view archive runtime & best grade, and share highlights.
- **Career & Codex Hub** — 5 tabs (**Analytics**, **Matchups**, **Codex**, **Trophies**, **Quests**) with a top snapshot strip (`Win Rate`, `Peak Lv`, `Tower ★`, `Crowns`), weekly XP quests, head-to-head deltas, and shareable Career Cards.

---

## Complete 20-Floor Challenge Tower Guide

**Star Criteria (`ChallengeTowerCatalog.starsForVictory`):**
- ★ **1 Star:** Clear the floor
- ★★ **2 Stars:** Finish with `>= 45%` HP **or** land a `4+` hit combo
- ★★★ **3 Stars:** Finish with `>= 65%` HP **and** land a `5+` hit combo

| Floor | Tier | Title | Opponent | Stage | Diff. | FT | Mutators / Tuning |
| :---: | :--- | :--- | :--- | :--- | :---: | :---: | :--- |
| 1 | Classic | Initiation Spar | Rook | Neon Rooftop | Easy | 1 | Standard |
| 2 | Classic | Windrunner Trial | Lyn | Sky Dojo | Easy | 1 | Turbo Speed |
| 3 | Classic | Orbital Drift | Sable | Cyber Street | Normal | 2 | Low Gravity |
| 4 | Classic | Muay Thai Surge | Mira | Fight Club | Normal | 2 | 50% Start Meter |
| 5 | Classic | Iron Wall | Gor | Industrial Factory | Normal | 2 | 125% DMG |
| 6 | Classic | Razor Edge | Kaelen | Arctic Base | Normal | 2 | Glass Cannon, 135% DMG |
| 7 | Classic | Hyperdrive Lab | Nyx | Space Station | Hard | 2 | Hyper Meter, 100% Start Meter |
| 8 | Classic | Tempest Citadel | Seraph | Ancient Temple | Hard | 2 | Turbo Speed, Low Gravity |
| 9 | Classic | Colossus Foundry | Drax | Volcanic Forge | Hard | 2 | 135% DMG, 25% Start Meter |
| 10 | Classic Finale | Aether Sovereign | Titan | Final Throne | Hard | 3 | Turbo Speed, Glass Cannon, 140% DMG, 50% MTR |
| 11 | Elite | Volt Barrage | Kaelen | Neon Rooftop | Hard | 2 | Hyper Meter, 75% Start Meter |
| 12 | Elite | Crescent Gale | Lyn | Sky Dojo | Hard | 2 | Low Gravity, Turbo Speed, 125% DMG |
| 13 | Elite | Shadow Circuit | Sable | Cyber Street | Hard | 2 | Glass Cannon, Turbo Speed, 130% DMG |
| 14 | Elite | Crimson Clinch | Mira | Fight Club | Hard | 2 | Hyper Meter, 130% DMG, 50% MTR |
| 15 | Elite | Cage Breaker | Gor | Industrial Factory | Hard | 3 | 145% DMG, 50% MTR |
| 16 | Boss Rush I | Frost Sovereign | Nyx | Arctic Base | Hard | 2 | Hyper Meter, Low Gravity, 135% DMG, 100% MTR |
| 17 | Boss Rush II | Orbital Archon | Seraph | Space Station | Hard | 2 | Turbo Speed, Hyper Meter, 135% DMG, 100% MTR |
| 18 | Boss Rush III | Magma Titan | Drax | Volcanic Forge | Hard | 2 | Glass Cannon, 145% DMG, 50% MTR |
| 19 | Boss Rush IV | Eclipse Warden | Rook | Ancient Temple | Hard | 3 | Turbo Speed, Glass Cannon, 145% DMG, 75% MTR |
| 20 | **Grand Finale** | **Grand Apex Omega** | **Titan** | **Final Throne** | **Hard** | **3** | **Turbo Speed, Glass Cannon, Hyper Meter, 150% DMG, 100% MTR** |

---

## Combat Mechanics, Frame Data & Controls

The deterministic combat engine (`engine/CombatEngine.kt`) ticks at 60 Hz with input buffering (`CombatInputBuffer.kt`), hitstop frames, adaptive AI tracking (`AdaptiveAiTracker.kt`), and exact hit geometry (`CombatHitGeometry.kt`).

- **Meter Economics:** `EX Special = 35%` meter • `Aether Burst (combo breaker) = 50%` meter • `Ultimate = 100%` meter
- **AI Difficulties:** `Easy` (`0.35` react / `0.22` block / `0.25` punish) • `Normal` (`0.65 / 0.48 / 0.55`) • `Hard` (`0.92 / 0.78 / 0.86`)
- **Playstyle Tags (Post-Match):** `PARRY MASTER`, `COMBO SPECIALIST`, `COUNTER PUNCHER`, `PRESSURE ENGINE`, `IRON GUARD`, `GRAPPLER`, `SNIPER`, `ALL-ROUNDER`
- **HUD Focus Mode:** Toggle secondary telemetry off mid-match with the `48dp` Focus Mode button for an unobstructed 3D fight view.

### Official Action Frame Data Table

Values sourced directly from `ActionType` in `app/src/main/java/com/example/model/CombatModels.kt` (60 FPS frames):

| Action | Startup | Active | Recovery | Total | Stamina Cost |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `LIGHT_1` | 4f | 5f | 8f | 17f | 5 |
| `LIGHT_2` | 5f | 6f | 9f | 20f | 6 |
| `LIGHT_3` | 6f | 7f | 13f | 26f | 8 |
| `HEAVY` | 11f | 8f | 18f | 37f | 16 |
| `LOW_SWEEP` | 6f | 7f | 14f | 27f | 10 |
| `ANTI_AIR_LAUNCHER` | 5f | 9f | 15f | 29f | 22 |
| `AIR_LIGHT` | 4f | 6f | 8f | 18f | 6 |
| `AIR_HEAVY` | 9f | 8f | 12f | 29f | 14 |
| `AIR_SPECIAL` | 8f | 14f | 14f | 36f | 28 |
| `SPECIAL` | 9f | 14f | 16f | 39f | 32 |
| `EX_SPECIAL` | 6f | 15f | 13f | 34f | 18 (+35% MTR) |
| `GRAB` | 7f | 7f | 17f | 31f | 12 |
| `ULTIMATE` | 16f | 26f | 22f | 64f | 0 (+100% MTR) |
| `AETHER_BURST` | 4f | 10f | 12f | 26f | 0 (+50% MTR) |
| `DODGE` / `SIDESTEP` | 2f | 12f | 5f / 4f | 19f / 18f | 14 / 12 |
| `WAKEUP_ROLL` | 2f | 12f | 4f | 18f | 0 |

### Training Lab Dummy Presets (11 Presets)

`Stand` • `Stand Guard` • `Crouch Guard` • `Random Guard` • `Jump` • `Wakeup Sweep` • `Counter` • `Drill: Block` • `Drill: Anti-Air` • `Drill: Whiff` • `Drill: Parry`

### Touch Controls & Freeform Layout Editor

- **Left:** Translucent virtual joystick with cardinal directional tick marks (drag to move, flick up to jump, hold down to crouch, double-tap center ring to dodge).
- **Right:** Sleek circular action cluster (`LIGHT`, `HEAVY`, `SPECIAL`, `BLOCK` hold, `THROW`, optional `DODGE`, `EX`, `STEP IN` / `STEP OUT`, contextual pulsing `BURST` and `ULTIMATE`).
- **Freeform Touch Layout Editor:** Drag and scale every touch control independently on normalized screen coordinates, persisted in DataStore.

### Keyboard & Gamepad Bindings

| Action | Default Key | Action | Default Key |
| :--- | :---: | :--- | :---: |
| Move Left / Right | `A` / `D` | Light / Heavy / Special | `J` / `K` / `L` |
| Jump / Crouch | `W` / `S` | EX Special (`35%` MTR) | `R` |
| Sidestep In / Out | `Q` / `E` | Aether Burst (`50%` MTR) | `B` |
| Block / Parry (Hold) | `I` | Throw / Grab | `O` |
| Dodge / Dash | `Shift` | Hardware Gamepad | `GamepadInputRouter.kt` |

---

## 3D Rendering Engine, Visual Styles & Performance

Built directly on **OpenGL ES 3.0** (`app/src/main/java/com/example/gl/`):

| Visual Style (`VisualStyle`) | Shader Mode | Graphics Quality (`GraphicsQuality`) | Render Scale | Particles | Shadow Map |
| :--- | :---: | :--- | :---: | :---: | :---: |
| **Realistic PBR** | `0` | **High (Native)** | `1.00×` | `100%` | `1024×1024` |
| **Cel-Shaded Anime** | `1` | **Balanced (0.85×)** | `0.85×` | `75%` | `768×768` |
| **Neon Arcade** | `2` | **Performance (0.7×)** | `0.70×` | `50%` | `512×512` |

**Key Engine Optimizations:**
- **Zero-GC Render Loops:** `ArenaRenderer3D.kt` (including all 13 stage shadow casters and VFX passes), `FighterRenderer3D.kt`, and `CombatGLSurfaceView.kt` reuse pre-allocated scratch `FloatArray` fields with zero per-frame array allocations.
- **Efficient PBR Shaders (`ShaderProgram.kt`):** Polynomial Fresnel approximations, branched metallic anisotropic (`metal > 0.05`) & clearcoat (`clearcoatMask > 0.01`) passes, early-exit point-light evaluation (`ndotl <= 0.0`), aerial horizon fog blending, and interleaved-gradient-noise soft shadow filtering (`PCF 2×2`, `5-tap`, `9-tap`).
- **Dynamic Point-Light Priority:** Fresh impact sparks claim slot-0 point-light priority with quadratic decay so clashes illuminate both fighters even during projectile exchanges.
- **Articulated Fighters & Halo VFX:** 10 silhouettes with procedural armor, hydraulic pistons, glowing energy blades, flowing cloth/belts, dual-layer slash ribbons + EX/Ult echo arcs, and counter-rotating energy aura halo rings on perfect blocks, Aether Bursts, EX Specials, and Ultimates.
- **Background Texture Thread (`GlTextureThread.kt`):** Keeps texture decoding/uploading off the main UI thread.

---

## Architecture & Data Flow

```mermaid
flowchart LR
    UI["Jetpack Compose M3\n(14 Screens • MinimalSurfaceTokens)"]
    VM["ViewModels & Input\n(GameViewModel • CloudSyncViewModel\nKeyboard • Gamepad • LiveInputLatch)"]
    ENG["Deterministic CombatEngine\n(60 Hz • Input Buffer • AI Brain\nAdaptive Tracker • Replay/Training)"]
    GL["OpenGL ES 3.0 Pipeline\n(CombatGLSurfaceView • PBR Shaders\nFighterRenderer3D • ArenaRenderer3D)"]
    AUD["CombatAudioEngine\n(Procedural Synth SFX)"]
    DATA["Local Persistence\n(DataStore • MatchReplayRepository)"]
    AI["Firebase AI Logic + App Check\n(Fight Coach • Art Studio • Scout)"]
    CLOUD["Firebase Auth + Firestore\n(Google Sign-In via CredentialManager)"]

    UI <--> VM
    VM --> ENG
    ENG --> GL
    ENG --> AUD
    VM <--> DATA
    VM <--> AI
    VM <--> CLOUD
    GL --> UI
```

---

## AI, Cloud & Audio Integrations

- **Gemini AI Fight Coach (`ai/FightCoachViewModel.kt`):** Powered by **Firebase AI Logic (`Firebase.ai`)** with App Check. Streams post-match telemetry analysis, answers follow-up questions, and offers contextual quick-prompt pills (*Counter special*, *Best EX route*, *Fix whiffs*, *Defense*, *Anti-air*).
- **AI Art Studio (`ai/ArtStudioViewModel.kt`):** View, edit/remix, and share bundled key art, fighter portraits, arena concepts, and custom victory posters.
- **Cloud Sync (`cloud/CloudSyncRepository.kt` & `GoogleAuthHelper.kt`):** Optional **Google Sign-In via Jetpack Credential Manager** paired with **Firebase Firestore** (zero-trust `firestore.rules`) for durable cross-device sync.
- **Local Storage (`data/`):** **DataStore Preferences** (`PlayerPrefsRepository.kt`) and replay archive storage (`MatchReplayRepository.kt`).
- **Procedural Combat Audio (`audio/CombatAudioEngine.kt`):** Low-latency synthesized hits, parries, dashes, guard breaks, and UI feedback cues.

---

## All Screens & UI Surfaces

All 12 navigation routes (`ScreenRoute`) plus supporting studio & modal overlays:

| Screen / File | Purpose |
| :--- | :--- |
| `MainMenuScreen.kt` | Grouped 3-zone `NavigationRail`, hero backdrop, live 3D showcase turntable card with `PWR/SPD/RCH` bars, mode tiles |
| `CharacterSelectScreen.kt` | Roster grid, archetype tag, win/loss/combo record, trial mastery badge, special + `ULTIMATE` badge, move preview, frame data, AI Scout |
| `StageSelectScreen.kt` | Filterable 13-stage gallery with `LOW-G`, `EDGE HEAT`, and `WET / REFLECT` tags, hazard toggle, matchup chip |
| `CombatHudOverlay.kt` | Edge-to-edge 3D fight HUD with Focus Mode toggle, specular-sheen health bars, stamina/meter/guard bars, floating text, spectator strip, pause & frame-data drawer |
| `PostMatchScreen.kt` | Victory/Defeat header, grade + playstyle badge, compact 3×2 combat stat matrix, PB badges, H2H delta, Mastery XP bar, AI Fight Coach, Share & Save Replay |
| `ChallengeTowerScreen.kt` | Spire backdrop, 20-floor ladder, fighter switcher, tier filters, completion %, speedrun PB totals, Daily Tower Bounty |
| `TournamentBracketScreen.kt` | 8-fighter elimination bracket, `QF • SF • FINAL` progress pips, seed code, share recap, champion streak |
| `CareerHubScreen.kt` | Spire backdrop, top snapshot strip (`Win Rate`, `Peak Lv`, `Tower ★`, `Crowns`), Analytics, Matchups, Codex, Trophies, Weekly Quests |
| `ReplayTheaterScreen.kt` | Filter/search/sort replays, favorites, keyframe bookmarks, total runtime & best-grade summary, share highlights |
| `CustomizeStudioScreen.kt` | Visual themes, callsign/profile, audio mixing, combat rulesets, touch preset customization |
| `SettingsScreen.kt` | Graphics quality, visual styles, haptics, accessibility, key remapping, Freeform Touch Layout Editor, onboarding replay |
| `CloudHubScreen.kt` | Google Sign-In status, cloud sync state, error reporting, sign-out controls |

---

## Project Structure

```text
docs/screenshots/                    # 4 full-screen landscape UI preview mockups (kept out of APK)
app/src/main/res/drawable/           # Launcher icon, hero art, 4 mode banners, 10 portraits, 13 stage backdrops
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge entry point & Compose host
├── ai/                              # Firebase AI Logic (Fight Coach, Art Studio, BundledArtCatalog, Share Helpers)
├── audio/                           # Procedural CombatAudioEngine
├── cloud/                           # GoogleAuthHelper, CloudSyncRepository, FirestoreErrorHandler
├── data/                            # PlayerPrefsRepository (DataStore), MatchReplayRepository
├── engine/                          # CombatEngine, CombatAiBrain, InputBuffer, HitGeometry, MatchReplay, TrainingRecorder
├── gl/                              # OpenGL ES 3.0 PBR shaders, MeshPrimitives, Fighter/Arena renderers, GLSurfaceView
├── model/                           # FighterCatalog, StageCatalog, Tower, Tournament, Mastery, FrameData, Models
├── ui/
│   ├── components/                  # Controls cluster, meter bars, MinimalSurfaceTokens, modals, portraits, analytics
│   ├── screens/                     # 14 full screens (MainMenu, Select, HUD, PostMatch, Tower, Career, Replay, etc.)
│   └── theme/                       # Material 3 Theme, Typography, Shapes, Color tokens
└── viewmodel/                       # GameViewModel, CloudSyncViewModel, Keyboard/Gamepad controllers, LiveInputLatch
```

---

## Tech Stack & Key Dependencies

- **AGP:** `9.1.1` • **Kotlin:** `2.4.21` • **Java:** `11`
- **SDK:** `minSdk = 24` • `targetSdk = 36` • `compileSdk = 36`
- **Application ID:** `com.aistudio.aetherclash.vqrkzm` (`namespace = "com.example"`)
- **UI:** Jetpack Compose BOM `2026.06.01`, Material 3, Material Icons Extended, Coil `2.7.0`
- **State & Storage:** Lifecycle ViewModel/Compose `2.8.7`, Coroutines `1.10.2`, DataStore Preferences `1.1.7`
- **Firebase BoM `35.1.0`:** `firebase-ai`, `firebase-firestore`, `firebase-auth`, `firebase-appcheck-recaptcha`, `firebase-appcheck-debug`
- **Identity:** AndroidX Credentials `1.5.0`, Google ID `1.1.1`
- **Testing:** JUnit `4.13.2`, Robolectric `4.16.1`, Compose UI Test JUnit4, Coroutines Test `1.10.2`

---

## Testing Suite Matrix

**28 JVM & Robolectric test files** live under `app/src/test/java/com/example/`:

| Category | Test Files |
| :--- | :--- |
| **Combat Core & Boundaries** | `CombatEngineTest.kt`, `CombatArchitectureBoundaryTest.kt`, `CombatWaveOneTest.kt`, `CombatWaveThreeTest.kt`, `AuditFixesTest.kt` |
| **Graphics, AI & Persistence** | `WaveSixGraphicsPolicyTest.kt`, `ArtStudioPromptTest.kt`, `SettingsPersistenceTest.kt` |
| **UI Smoke Flows** | `LaunchToFightSmokeTest.kt`, `UiFlowsSmokeTest.kt`, `WaveThreeUiSmokeTest.kt`, `WaveFourUiSmokeTest.kt`, `WaveFiveUiSmokeTest.kt`, `ExampleRobolectricTest.kt` |
| **Pure JVM & Feature Waves** | `WaveOneUpgradesTest.kt`, `WaveThreeUpgradesTest.kt`, `WaveFourPureJvmTest.kt`, `WaveFivePureJvmTest.kt`, `WaveSevenFeaturesTest.kt`, `WaveEightFeaturesTest.kt`, `WaveNineFeaturesTest.kt`, `WaveTenFeaturesTest.kt`, `WaveElevenFeaturesTest.kt`, `WaveTwelveFeaturesTest.kt`, `WaveThirteenFeaturesTest.kt`, `WaveFourteenFeaturesTest.kt`, `WaveFifteenFeaturesTest.kt`, `WaveSeventeenFeaturesTest.kt` |

---

## Build, Run & Capture Live Device Screenshots

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run all unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Capture raw runtime screenshots from a connected device or emulator
mkdir -p docs/screenshots
adb exec-out screencap -p > docs/screenshots/live_main_menu.png
adb exec-out screencap -p > docs/screenshots/live_character_select.png
adb exec-out screencap -p > docs/screenshots/live_combat_hud.png
adb exec-out screencap -p > docs/screenshots/live_post_match.png
adb exec-out screencap -p > docs/screenshots/live_challenge_tower.png
adb exec-out screencap -p > docs/screenshots/live_tournament.png
```

---

## Security & Firebase Notes

- **No hardcoded API keys:** Gemini features use **Firebase AI Logic** + **App Check**. Optional environment variables go through `.env` / AI Studio Secrets (see `.env.example`).
- **Firestore Security Rules:** Defined in `firestore.rules`, schema documented in `firebase-blueprint.json`, rules validated in `firestore.test.js`.
- **Google Sign-In Only:** Cloud sync uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption`).
- **Least-Privilege Permissions:** Zero broad storage permissions; sharing uses standard `Intent.ACTION_SEND` helpers.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, OpenGL ES 3.0, and Firebase AI Logic.</sub>
</div>
