<div align="center">

<img src="app/src/main/res/drawable/aether_clash_icon_radiant_1798367953922.jpg" alt="Aether Clash App Icon" width="144" />

# Aether Clash

**Native Android 3D 1v1 Fighting Game • OpenGL ES 3.0 PBR • Jetpack Compose Material 3 • Firebase AI Logic**

[![Platform](https://img.shields.io/badge/Platform-Android_7.0+_(API_24–36)-00E5FF?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin_2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_M3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Graphics](https://img.shields.io/badge/Renderer-OpenGL_ES_3.0_PBR-FF2A55?style=flat-square)](https://www.khronos.org/opengles/)
[![Backend](https://img.shields.io/badge/AI_%26_Cloud-Firebase_AI_Logic_%7C_Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black)](https://firebase.google.com)
[![CI](https://img.shields.io/badge/CI-GitHub_Actions_(Android_CI)-2088FF?style=flat-square&logo=githubactions&logoColor=white)](.github/workflows/android-ci.yml)
[![Tests](https://img.shields.io/badge/Tests-35_JVM_%26_Robolectric_Suites-10B981?style=flat-square)](#testing-suite-matrix)

<br />

[Overview](#overview) · [Screenshots](#app-screenshots--ui-previews) · [Fighter Roster](#fighter-roster-10-unique-fighters) · [3D Arenas](#3d-arenas--stage-mechanics-13-stages) · [Build & CI](#build-ci--capture-live-device-screenshots) · [Contributing](#contributing)

<br />

<img src="docs/screenshots/combat_hud.jpg" alt="Aether Clash Live 3D Combat Preview" width="100%" />

</div>

---

## Table of Contents

1. [Overview](#overview)
2. [App Screenshots & UI Previews](#app-screenshots--ui-previews)
   - [Full-Screen UI Previews](#full-screen-ui-previews)
   - [Mode Banners & Hero Key Art](#mode-banners--hero-key-art)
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
15. [Build, CI & Capture Live Device Screenshots](#build-ci--capture-live-device-screenshots)
16. [Recent Engineering Highlights](#recent-engineering-highlights)
17. [Security & Firebase Notes](#security--firebase-notes)
18. [Contributing](#contributing)
19. [License](#license)

---

## Overview

**Aether Clash** is a native Android 3D 1v1 fighting game built with **Kotlin**, **Jetpack Compose (Material 3)**, and a custom **OpenGL ES 3.0 PBR rendering pipeline**.

It pairs deterministic 60 Hz arcade combat (startup/active/recovery frame data, hitstop, cancels, 3D sidesteps, parries, EX specials, Aether Bursts, guard breaks, and cinematic Ultimates) with deep progression (**20-Floor Challenge Tower**, **8-Fighter Tournament Bracket**, **Arcade**, **Survival**, **Replay Theater**, **Career & Codex Hub**), local 2-player duels, customizable touch/keyboard/gamepad controls, procedural combat audio, optional **Firebase Auth + Firestore** cloud sync, and Gemini-powered features via **Firebase AI Logic** (**AI Fight Coach**, **Matchup Scout**, and **AI Art Studio**).

---

## App Screenshots & UI Previews

> **Screenshot Transparency Note:** This cloud build environment does not have an attached Android Emulator or ADB for capturing raw `screencap` output directly from a device. The **16 full-screen landscape UI previews** in `docs/screenshots/` are illustrated UI previews depicting the app's Material 3 layouts, and the **36 bundled raster images** below them are the exact high-resolution drawables shipped in `app/src/main/res/drawable/` (plus 3 adaptive launcher XML vectors). When running locally on a device or emulator, follow [Build, CI & Capture Live Device Screenshots](#build-ci--capture-live-device-screenshots) to capture and swap in raw runtime screenshots.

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
      <sub>Two-pane summary with <code>S/A/B/C</code> grade badge, dynamic playstyle tag (e.g., <code>PARRY MASTER</code>), compact 3×2 combat stat matrix, instant offline coaching tip, Mastery XP bar, streaming Gemini Fight Coach, and quick-prompt pills.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/challenge_tower.jpg" alt="Challenge Tower UI Preview" width="100%" /><br />
      <strong>Challenge Tower & Tier Modifiers</strong><br />
      <sub>Obsidian spire backdrop, Classic/Elite/Boss Rush tier pills, 20-floor progression ladder with 1–3★ criteria, speedrun rank, and daily bounty XP bonus.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/replay_theater.jpg" alt="Replay Theater UI Preview" width="100%" /><br />
      <strong>Replay Theater & Matchup Scouting</strong><br />
      <sub>Holographic archive backdrop, search &amp; grade/mode filters, favorites, keyframe bookmarks, and a compact matchup scouting snapshot (styles, <code>PWR/SPD</code> delta, runtime).</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/tournament_bracket.jpg" alt="Tournament Bracket UI Preview" width="100%" /><br />
      <strong>Tournament Bracket & Tale of the Tape</strong><br />
      <sub>8-fighter elimination tree across Quarterfinals, Semifinals, and Grand Final, <code>BO3/BO5</code> final toggle, shareable seed codes, and active-match <code>HP/PWR/SPD</code> tale of the tape.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/stage_select.jpg" alt="Stage Select UI Preview" width="100%" /><br />
      <strong>Stage Select & Live Arena Backdrop</strong><br />
      <sub>Full-bleed live arena preview behind a subtle scrim, environmental filter chips (<code>ALL</code>, <code>LOW-G</code>, <code>EDGE HEAT</code>, <code>WET</code>), hazard toggle, and 13-stage thumbnail strip.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/ghost_lab.jpg" alt="Shadow Ghost Lab UI Preview" width="100%" /><br />
      <strong>Shadow Ghost Lab & Behavioral DNA</strong><br />
      <sub>Violet holographic echo arena inside Career Hub displaying distilled <code>ShadowGhostDna</code> profiles (<code>RUSHDOWN</code>, <code>ZONER</code>, <code>TURTLE</code>, <code>GRAPPLER</code>), <code>AGG/GRD/SP</code> stats, grade badge, and one-tap <code>FIGHT</code> duels.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/career_hub.jpg" alt="Career and Codex Hub UI Preview" width="100%" /><br />
      <strong>Unified Career & Codex Hub</strong><br />
      <sub>Top snapshot strip (<code>WIN RATE</code>, <code>PEAK LV</code>, <code>TOWER ★</code>, <code>CROWNS</code>), <code>WEEKLY XP</code> &amp; <code>CLOUD →</code> pills, unified tab strip connecting Analytics, Matchups, Ghost Lab, Codex, Trophies, and Quests.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/tag_assist_combat.jpg" alt="Tag-Assist & Stage Destruction Combat Preview" width="100%" /><br />
      <strong>Tag-Assist Strikers, Auras & Stage Destruction</strong><br />
      <sub>Escalating <code>DMG L1/L2</code> shattered arena visuals, round-persistent floor cracks, glowing elemental fighter aura rings, evolving rival badge (<code>APEX</code>), and bottom-center <code>DC</code>, <code>AST</code>, and <code>AUTO</code> tactical pills.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/move_list_pause.jpg" alt="In-Pause Move List Card UI Preview" width="100%" /><br />
      <strong>In-Pause Move List & Auto-Combo Toggle</strong><br />
      <sub>Streamlined Pause modal with expandable fighter-specific Move List card covering Light Chain, Heavy, Signature Special, EX, Ultimate, Drive-Cancel Dash (<code>25 MTR</code>), Tag-Assist Striker (<code>12s CD</code>), and one-tap <code>AUTO: ON/OFF</code>.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/rivalry_overdrive.jpg" alt="Rivalry Banter, Overdrive & Arena Hazards Preview" width="100%" /><br />
      <strong>Rivalry Banter, Overdrive & Arena Hazards</strong><br />
      <sub>Pre-fight pairwise dialogue card during Round 1 fly-in, escalating storm lighting with <code>HAZARD</code> telegraph warnings, golden <code>OVERDRIVE</code> comeback aura, and Super-Armor clashes.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/perk_draft_league.jpg" alt="Run Perk Draft & Ghost League UI Preview" width="100%" /><br />
      <strong>Run Perk Draft & Offline Ghost League</strong><br />
      <sub>3-card passive perk draft between Survival waves &amp; Challenge Tower floors paired with the offline seasonal <strong>Ghost League</strong> ladder (<code>BRONZE</code> → <code>APEX</code>) inside Career Hub.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/rage_art_photo_mode.jpg" alt="Rage Art Cut-In & Photo Mode UI Preview" width="100%" /><br />
      <strong>Rage Art Cut-In & Photo Mode Orbit Camera</strong><br />
      <sub>Letterboxed cinematic freeze-frame Rage Art splash alongside breakable 3D arena pillars, airborne debris shards, and Pause-accessible <strong>Photo Mode</strong> with drag-to-orbit, 4 camera presets, and 5 color-grading filters.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/epilogue_bounties.jpg" alt="Daily Bounties, Season Track & Arcade Epilogue UI Preview" width="100%" /><br />
      <strong>Daily Bounties, Season Track & Arcade Epilogues</strong><br />
      <sub>3 rotating UTC-seeded Daily Bounties feeding a 6-tier Seasonal Reward Track inside Career Hub, paired with multi-panel illustrated <strong>Arcade Epilogue</strong> story cards and Mastery-gated alt palettes.</sub>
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

| **Replay Theater — Holographic Fight Archive** | **Cloud Nexus & Settings Sanctuary** |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_banner_replay_archive_1798451451692.jpg" alt="Replay Archive Hall Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_banner_cloud_nexus_1798451451824.jpg" alt="Cloud Nexus Sanctuary Banner" width="100%" /> |
| Full-bleed atmospheric backdrop framing saved replay curation, archive runtime stats, and the matchup scouting snapshot. | Orbital sanctuary backdrop shared by **Cloud Hub** (Google Sign-In & Firestore sync) and **Settings** (quick-jump controls & graphics tuning). |

| **Customize Studio — Fighter Armory Hangar** | **VS Clash — Pre-Match Arena Backdrop** |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_banner_customize_armory_1798451688546.jpg" alt="Customize Armory Hangar Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_vs_clash_arena_bg_1798016241982.jpg" alt="VS Clash Screen Backdrop" width="100%" /> |
| Full-bleed armory hangar backdrop framing **Customize Studio** skin, VFX hue, stage mood, audio, and one-tap **SHUFFLE** styling. | Pre-match VS Clash backdrop separating Character/Stage Select from live OpenGL ES 3.0 arena combat. |

| **Shadow Ghost Lab — Echo Arena Banner** | **Dynamic Stage Destruction & Tag-Assist Banner** |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_banner_ghost_lab_1798558015655.jpg" alt="Shadow Ghost Lab Arena Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_banner_stage_destruction_1798633758902.jpg" alt="Stage Destruction & Tag-Assist Banner" width="100%" /> |
| Full-bleed obsidian holographic arena backdrop backing the **Ghost Lab** tab inside Career Hub with shareable `AETHER-GHOST:...` DNA codes and evolving rival tiers (`ECHO` → `NEMESIS`). | Shattered obsidian arena fissures and dashing striker burst illustrating escalating Corner Break stage destruction (`DMG L1/L2`) and Tag-Assist call-ins (`BundledArtCatalog.stageDestructionBannerRes()`). |

| **Apex Dynamics — Super-Armor & Storm Arena** | **Sovereign Impact — Shattering Pillars & Parry Counter** |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_banner_apex_dynamics_1798634555962.jpg" alt="Apex Dynamics Super-Armor Clash Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_banner_sovereign_impact_1798635612061.jpg" alt="Sovereign Impact Shattering Pillars Banner" width="100%" /> |
| Registered via <code>BundledArtCatalog.apexDynamicsBannerRes()</code> highlighting Overdrive comeback clashes, dynamic lightning weather escalation, and interactive floor hazard eruptions. | Registered via <code>BundledArtCatalog.sovereignImpactBannerRes()</code> showcasing destructible 3D stage pillars, flying debris, Parry Counters, Ground Bounce &amp; Wall Splat physics, and Rage Art cut-ins. |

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
- **Tournament Bracket** — Seeded 8-fighter elimination bracket with shareable seed codes, best-of-final toggle, `QF • SF • FINAL` progress indicators, active-match **Tale of the Tape** (`HP/PWR/SPD` delta), crowns, and champion streak tracking.
- **Challenge Tower (20 Floors)** — Escalating ladder across Classic (`F1–10`), Elite (`F11–15`), and Boss Rush (`F16–20`) tiers with 1–3★ conditions, speedrun PBs & rank, completion %, and a **Daily Tower Bounty** for bonus Mastery XP.
- **Training Lab** — Live frame-data side sheet, 11 dummy presets, input recording/playback, combo trial browser (3 per fighter), and one-tap **DRILL** directly from Post-Match.
- **Spectator / Exhibition Mode** — Watch CPU vs CPU fights with `1x`/`2x` speed toggle, live distance & meter telemetry strip, pause, and exit controls.
- **Replay Theater** — Save graded matches, filter by mode/grade/favorites, search by fighter or stage, bookmark keyframes, inspect a **matchup scouting snapshot** (styles, `PWR/SPD` comparison, runtime in seconds), view archive runtime & best grade, and share highlights.
- **Career & Codex Hub** — 5 tabs (**Analytics**, **Matchups**, **Codex**, **Trophies**, **Quests**) with a top snapshot strip (`Win Rate`, `Peak Lv`, `Tower ★`, `Crowns`), direct `CLOUD →` hub switcher pill, weekly XP quests, head-to-head deltas, and shareable Career Cards.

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
- **Efficient PBR Shaders (`ShaderProgram.kt`):** Polynomial Fresnel approximations, upward-biased Fresnel silhouette rim contours across PBR, Cel-Anime, and Neon Arcade styles, procedural arena floor scuff roughness micro-variation, subtle radial floor sheen ripple, harmonic energy-grid pulsing, branched metallic anisotropic (`metal > 0.05`) & clearcoat (`clearcoatMask > 0.01`) passes, early-exit point-light evaluation (`ndotl <= 0.0`), aerial horizon fog blending, dynamic `uPostFxPulse` radial vignette tightening, and interleaved-gradient-noise soft shadow filtering (`PCF 2×2`, `5-tap`, `9-tap`).
- **Atmospheric Skybox Shaders (`SkyboxShader`):** Twinkling polar stars behind the Arctic Base aurora, nebula depth band on Space Station/Final Throne, golden-hour sun corona shimmer ring (Sky Dojo, Desert Ruins, Ancient Temple), and volumetric diagonal light shafts.
- **Dynamic Camera & Impact Feel (`CombatGLSurfaceView.kt`):** Tighter live-combat & KO slow-mo zoom/FOV sweeps, subtle Dutch-angle camera roll during Ultimate cut-ins, guard breaks, KO slow-mo, and heavy shake, plus auto-spawned 3D shockwaves and slot-0 point-light priority for fresh impact sparks.
- **Articulated Fighters, Wind Particles & Shockwave VFX:** 10 silhouettes with procedural armor, hydraulic pistons, glowing energy blades, flowing cloth/belts, dual-layer slash ribbons + trailing echo arcs on Heavy/Launcher/EX/Ultimate strikes, rising ground pressure-wave rings, counter-rotating energy aura halo rings, and sinusoidal wind-swaying ambient particles (`SNOW`, `CHERRY_BLOSSOM`, `EMBERS`, `STEAM_SPARKS`, `SHATTER_SPARKS`).
- **Background Texture Thread (`GlTextureThread.kt`):** Keeps texture decoding/uploading off the main UI thread.

---

## Architecture & Data Flow

```mermaid
flowchart LR
    UI["Jetpack Compose M3\n(12 Routes • 21 Modular Files\nAetherThemeTokens)"]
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
- **Procedural Combat Audio (`audio/CombatAudioEngine.kt`):** Versioned `v3_` synthesized WAV cache with multi-layer sub-bass drop + transient crack + soft-clipped noise snap (`synthImpactLayer`), shimmering bell-chord decay (`synthBellChord`), combo-pitch risers (capped at `1.48×`), stereo pan spread on combat exchanges, and dynamic music layering (ghost kick, alternating hi-hat accents, downbeat octave pad breath).

---

## All Screens & UI Surfaces

All 12 navigation routes (`ScreenRoute`) plus supporting studio & modal overlays:

| Screen / File | Purpose |
| :--- | :--- |
| `MainMenuScreen.kt` *(+ 3 modules)* | Live-themed hero backdrop, grouped 3-zone `NavigationRail`, compact **Quick-Play bar** (`QUICK`, `CONTINUE`, `GHOST`), Quick Match card, 3D showcase turntable card with `PWR/SPD/RCH` bars, and categorized mode tiles (`MainMenuModeGrid.kt`, `MainMenuSections.kt`, `MainMenuShowcase.kt`) |
| `CharacterSelectScreen.kt` *(+ 3 modules)* | Live-themed roster grid, archetype filter, win/loss/combo record, trial mastery badge, special + `ULTIMATE` badge, move preview, frame data, AI Scout, and shareable matchup codes (`CharacterSelectTurntableCard.kt`, `CharacterSelectRosterPanel.kt`, `CharacterSelectRosterGrid.kt`) |
| `StageSelectScreen.kt` | Filterable 13-stage gallery with live full-bleed stage backdrop preview, `LOW-G`, `EDGE HEAT`, and `WET / REFLECT` tags, hazard toggle, matchup chip |
| `CombatHudOverlay.kt` | Edge-to-edge 3D fight HUD with Clutch Zone radial vignette, Final Round/Ghost timer highlights, Corner Durability pips, Focus Mode toggle, specular-sheen health bars, floating text, pause & frame-data drawer |
| `PostMatchScreen.kt` | Victory/Defeat header, grade + playstyle badge, compact 3×2 combat stat matrix, **Match-over-Match Delta strip**, instant offline tip, **one-tap Prescribed Training Drill button**, Mastery XP bar, delta-aware AI Fight Coach, Share & Save Replay |
| `ChallengeTowerScreen.kt` | Spire backdrop, 20-floor ladder, fighter switcher, tier filters, completion %, speedrun PB totals, Daily Tower Bounty |
| `TournamentBracketScreen.kt` | 8-fighter elimination bracket, `QF • SF • FINAL` progress pips, active **Tale of the Tape** comparison bar, seed code, share recap, champion streak |
| `CareerHubScreen.kt` | Spire & Ghost Lab backdrops, top snapshot strip (`Win Rate`, `Peak Lv`, `Tower ★`, `Crowns`), `CLOUD →` switcher pill, Analytics, Matchups, **Ghost Lab**, Codex, Trophies, Weekly Quests |
| `ReplayTheaterScreen.kt` | Holographic archive backdrop, filter/search/sort replays, favorites, keyframe bookmarks, matchup scouting snapshot, **one-tap `GHOST` duel button**, share highlights |
| `CustomizeStudioScreen.kt` *(+ 2 modules)* | Armory hangar backdrop, one-tap **SHUFFLE** look button, fighter skins, VFX hues, stage moods, themes, callsign/profile, audio mixing, combat rulesets (`CustomizeVisualThemeTabs.kt`, `CustomizeProfileAudioRulesTabs.kt`) |
| `SettingsScreen.kt` *(+ 1 module)* | Tabbed Settings Studio (`LOOK`, `LAYOUT`, `HUD`, `CONTROLS`, `AUDIO`, `PROFILES`) with live search, graphics quality, visual styles, haptics, accessibility, key remapping, Freeform Touch Layout Editor, and JSON backup (`SettingsStudioPanels.kt`) |
| `CloudHubScreen.kt` | Orbital sanctuary backdrop, `CAREER →` switcher pill, Google Sign-In status, cloud sync state, error reporting, sign-out controls |

---

## Project Structure

```text
.github/workflows/android-ci.yml     # GitHub Actions CI: build, test, lint & debug APK artifact upload
docs/screenshots/                    # 16 full-screen landscape UI previews (kept out of APK)
use this app/                        # Post-build APK drop folder (APKs are git-ignored; see use this app/README.md)
app/src/main/res/drawable/           # 36 raster drawables + 3 XMLs: icon, hero art, 10 mode banners, 10 portraits, 13 stages, VS bg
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
│   ├── screens/                     # 21 modular Kotlin files across 12 routes (MainMenu, Select, HUD, Settings, Studio, etc.)
│   └── theme/                       # Material 3 Theme, AetherThemeTokens, Typography, Shapes, Color tokens
└── viewmodel/                       # GameViewModel, CloudSyncViewModel, Keyboard/Gamepad controllers, LiveInputLatch
app/src/test/java/com/example/       # 35 JVM & Robolectric test suites + UiTestScrollHelpers.kt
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

**35 JVM & Robolectric test suites** (plus shared helper `UiTestScrollHelpers.kt`) live under `app/src/test/java/com/example/`:

| Category | Test Files |
| :--- | :--- |
| **Combat Core & Boundaries** | `CombatEngineTest.kt`, `CombatArchitectureBoundaryTest.kt`, `CombatWaveOneTest.kt`, `CombatWaveThreeTest.kt`, `AuditFixesTest.kt` |
| **Graphics, AI, Theming & Persistence** | `WaveSixGraphicsPolicyTest.kt`, `CinematicRendererMathTest.kt`, `ArtStudioPromptTest.kt`, `SettingsPersistenceTest.kt`, `UiCustomizationTest.kt`, `AscensionForgeTest.kt`, `ShadowGhostAndDeltaTest.kt`, `NextGenEvolutionTest.kt`, `ApexDynamicsTest.kt`, `SovereignImpactTest.kt` |
| **UI Smoke Flows** | `LaunchToFightSmokeTest.kt`, `UiFlowsSmokeTest.kt`, `WaveThreeUiSmokeTest.kt`, `WaveFourUiSmokeTest.kt`, `WaveFiveUiSmokeTest.kt`, `ExampleRobolectricTest.kt` *(helper: `UiTestScrollHelpers.kt`)* |
| **Pure JVM & Feature Waves** | `WaveOneUpgradesTest.kt`, `WaveThreeUpgradesTest.kt`, `WaveFourPureJvmTest.kt`, `WaveFivePureJvmTest.kt`, `WaveSevenFeaturesTest.kt`, `WaveEightFeaturesTest.kt`, `WaveNineFeaturesTest.kt`, `WaveTenFeaturesTest.kt`, `WaveElevenFeaturesTest.kt`, `WaveTwelveFeaturesTest.kt`, `WaveThirteenFeaturesTest.kt`, `WaveFourteenFeaturesTest.kt`, `WaveFifteenFeaturesTest.kt`, `WaveSeventeenFeaturesTest.kt` |

---

## Build, CI & Capture Live Device Screenshots

### Prerequisites

- **JDK 21** (used in CI; Java 11 bytecode target)
- **Android SDK 36** (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`)
- **Android Studio** (or command-line Gradle wrapper `./gradlew`)

### Local Build & Automatic APK Copy Hook

```bash
# Build debug APK (automatically copies Aether-Clash-debug.apk into "use this app/")
./gradlew :app:assembleDebug

# Run all JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Run Android Lint on the debug variant
./gradlew :app:lintDebug
```

> `app/build.gradle.kts` registers a configuration-cache-safe `CopyApkToUseThisAppTask` (`copyDebugApkToUseThisApp` / `copyReleaseApkToUseThisApp`) finalized on `assembleDebug` and `assembleRelease`. Binaries matching `*.apk` and `*.aab` are excluded by `.gitignore` so GitHub pushes and exports remain lightweight.

### GitHub Actions CI & Downloadable APKs

Every push and pull request to `main`/`master` runs `.github/workflows/android-ci.yml`:
1. Decodes `debug.keystore` from `debug.keystore.base64` if absent.
2. Runs `./gradlew --stacktrace :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.
3. Uploads the compiled APK as the **`aether-clash-debug-apk`** workflow artifact (and uploads test/lint reports on failure).

### Capture Raw Device Screenshots

To replace the illustrated previews in `docs/screenshots/` with live captures from your Android device or emulator:

```bash
mkdir -p docs/screenshots
adb exec-out screencap -p > docs/screenshots/live_main_menu.png
adb exec-out screencap -p > docs/screenshots/live_character_select.png
adb exec-out screencap -p > docs/screenshots/live_combat_hud.png
adb exec-out screencap -p > docs/screenshots/live_post_match.png
adb exec-out screencap -p > docs/screenshots/live_challenge_tower.png
adb exec-out screencap -p > docs/screenshots/live_tournament.png
```

---

## Recent Engineering Highlights

- **Light & Custom Theme Parity + Modular UI Split:** Refactored `MainMenuScreen` and `CharacterSelectScreen` into 8 focused modules (< 500 lines each) with live `AetherThemeTokens` styling across Main Menu, Character Select, Combat HUD, and all 11 `BackdropScreenId` screens—removing hardcoded dark-theme surface references from both primary entry screens.
- **Post-Build APK Hook & CI Artifact Delivery:** Added `CopyApkToUseThisAppTask` in `app/build.gradle.kts` to copy assembled debug/release APKs into `use this app/`, updated `.gitignore` to keep large binaries out of Git, and added `aether-clash-debug-apk` artifact upload to `.github/workflows/android-ci.yml`.
- **Combat Depth & Arena Drama:** Once-per-combo **Wall-Bounce** mechanics with 3-hit **Corner Durability & Corner Break** (`-36 HP`, `+18 MTR`, `FLOOR_CRACK` VFX, hitstop, inward spacing reset), **Final Round** gold tension lighting, and **Clutch Zone** crimson rim pulses + HUD radial vignette.
- **Shadow Ghost AI Lab:** Distills saved `MatchReplayTape` inputs into pure-JVM `ShadowGhostDna` profiles (`RUSHDOWN`, `TURTLE`, `ZONER`, `GRAPPLER`, `AERIAL`, `BALANCED`) feeding directly into `CombatAiBrain`. Challenge ghosts from the **Main Menu Quick-Play bar**, **Replay Theater**, or the unified **Career Hub → Ghost Lab** tab.
- **3D Visuals, Zero-GC Trails & Audio:** Unique articulated 3D **Victory poses** for all 10 fighter silhouettes, zero-allocation afterimage trail rendering in `FighterRenderer3D`, live Final Round/Clutch/Corner Break Fresnel rim pulses, plus `WALL_BOUNCE`, `CORNER_BREAK`, and `GHOST_CHIME` procedural `v3_` SFX.
- **Smarter AI Coach & Drill Linking:** Match-over-match telemetry deltas (`MatchDeltaSummary`) injected directly into the **Firebase AI Logic** prompt and rendered post-match alongside a one-tap **Prescribed Training Lab Drill** launcher (`TrainingDrillPrescription`). Pre-match scouting reports are now LRU-cached per matchup/difficulty/record key.
- **Visual Polish & Navigation:** Full-bleed Coil `AsyncImage` backdrops across Challenge Tower, Career Hub, **Ghost Lab**, Replay Theater, Cloud Hub, Settings, Stage Select (live selected stage), and Customize Studio (armory hangar); tabbed **Settings Studio** with live search, Quick-Play launch bar (`QUICK` / `CONTINUE` / `GHOST`), Career ↔ Cloud switcher pills, one-tap **SHUFFLE** look randomizer, and an **in-pause expandable Move List Card** with instant **Auto-Combo** toggle.
- **Next-Gen Combat & Progression Evolution:** **Drive-Cancel Dash** (`25` meter mid-attack cancel with shockwave & `DRIVE_CANCEL` SFX), **Dynamic Stage Destruction** (escalating `DMG L1/L2` heat & fissures on Corner Break), **Tag-Assist Striker Call-Ins** (`12s` cooldown partner attack, selectable in Character Select), **Cinematic Round 1 Fly-In & Corner Break Cameras**, **One-Button Auto-Combo** casual mode (`L → L → H → Special/EX`), **Shareable Checksummed Ghost DNA Codes** (`AETHER-GHOST:...` CRC-16) with **Evolving Rival Tiers** (`ECHO` → `VETERAN` → `APEX` → `NEMESIS`), round-persistent floor crack decals (`1800f`) & continuous elemental fighter aura rings, and archetype-tuned weapon/element hit SFX across all 10 fighters.
- **Apex Dynamics Update:** **Interactive 3D Arena Hazards** (`THERMAL VENT`, `SHOCK CONDUIT`, `CRYO PULSE`, `VOID RIFT` with 90-frame telegraphs & stage transitions), **Dynamic Mid-Match Weather & Lightning Pulses** escalating across rounds/destruction, **Overdrive Comeback State** (auto-triggered below 30% HP with golden-crimson aura & `+15%` meter surge) & **Super-Armor Clashes** (`ARMOR_CLASH` SFX, shockwave freeze), extended orbiting **Last-Hit Slow-Mo Finish Camera**, **Survival & Challenge Tower Passive Perk Draft** (8 stackable perks across 3-card drafts), **Pre-Fight Rivalry Banter Cards** (pairwise iconic exchanges + mirror matches), offline **Ghost League Seasonal Ladder** (`BRONZE` → `APEX` with LP, streaks & promotion bonuses), and **Post-Match Gemini AI Play-by-Play Highlight Recap Cards** (structured JSON via Firebase AI Logic `gemini-4-hydrogen` + `gemini-3.5-flash-lite` failover).

---

## Security & Firebase Notes

- **No hardcoded API keys:** Gemini features use **Firebase AI Logic** + **App Check**. Optional environment variables go through `.env` / AI Studio Secrets (see `.env.example`).
- **Firestore Security Rules:** Defined in `firestore.rules`, schema documented in `firebase-blueprint.json`, rules validated in `firestore.test.js`.
- **Google Sign-In Only:** Cloud sync uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption`).
- **Least-Privilege Permissions:** Zero broad storage permissions; sharing uses standard `Intent.ACTION_SEND` helpers.

---

## Contributing

Contributions, bug reports, balance tuning ideas, and real device screenshots are welcome!

1. Fork the repository and create a feature branch (`git checkout -b feat/my-improvement`).
2. Keep UI screens modular, use `LocalThemeTokens` / `MaterialTheme.colorScheme` for colors, preserve `48.dp` touch targets, `contentDescription`, and existing `testTag(...)` identifiers.
3. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` locally before opening a pull request.
4. For visual changes, attach real device or emulator screenshots captured with `adb exec-out screencap -p` in your PR description.

## License

No license file has been added to this repository yet. Add a `LICENSE` file (for example, MIT or Apache-2.0) to clarify terms for external use and contributions.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, OpenGL ES 3.0, and Firebase AI Logic.</sub>
</div>
