<div align="center">

<img src="src/main/resources/logo.png" alt="OreVision Logo" width="128" />

# OreVision

**Client-side X-Ray, ESP, Fullbright, Storage Inspector, and Smooth Zoom for Minecraft**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%2026.1%20%7C%2026.3-62B47A?style=flat-square)](https://github.com/Reggarfgod/orevision)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20NeoForge-3B82F6?style=flat-square)](https://github.com/Reggarfgod/orevision)
[![Version](https://img.shields.io/badge/Version-1.1.0-94E4D3?style=flat-square)](Changelog.md)
[![License](https://img.shields.io/badge/License-MIT-F59E0B?style=flat-square)](LICENSE)

[CurseForge](https://curseforge.com/minecraft/mc-mods/ore-vision) • [Source Code](https://github.com/Reggarfgod/orevision) • [Report an Issue](https://github.com/Reggarfgod/orevision/issues) • [Changelog](Changelog.md) • [Discord](https://discord.gg/HPWjqGxEkA)

</div>

---

**OreVision** is a standalone, client-only Minecraft mod built with **Stonecutter** for **Minecraft 1.21.1, 26.1, and 26.3** on both **Fabric** and **NeoForge**. It combines fast asynchronous chunk scanning for ores, storage blocks, and arbitrary custom blocks with entity ESP, player ESP (3D/2D boxes & skeleton ESP), a storage item inspector with filtering, built-in fullbright, spectator proximity warnings, and smooth scroll-adjustable zoom—wrapped in a clean, Sodium-inspired tabbed interface.

> **Client-Side Only & Standalone:** No server-side installation and no extra library mods required (only Fabric API on Fabric). Please respect server rules before using X-Ray or ESP features in multiplayer.

---

## Supported Versions & Requirements

| Minecraft | Loader | Loader / API Version | Java | Notes |
| --- | --- | --- | --- | --- |
| **1.21.1** (`1.21` – `1.21.1`) | Fabric | Fabric Loader `>=0.20.1` + Fabric API (`0.116.17+1.21.1`) | 21 | Optional: ModMenu (`11.0.3`) |
| **1.21.1** (`1.21` – `1.21.1`) | NeoForge | NeoForge (`21.1.252`) | 21 | Standalone |
| **26.1** | Fabric | Fabric Loader `>=0.20.1` + Fabric API (`0.144.0+26.1`) | 25 | Optional: ModMenu (`18.0.2`) |
| **26.1** | NeoForge | NeoForge (`26.1.0.19-beta`) | 25 | Standalone |
| **26.3** | Fabric | Fabric Loader `>=0.20.1` + Fabric API (`0.165.2+26.3`) | 25 | Optional: ModMenu (`21.0.1`) |
| **26.3** | NeoForge | NeoForge (`26.3.0.101`) | 25 | Standalone |

---

## Features

### Ore, Storage & Custom Block X-Ray
- **Ores Tab**: Auto-detects vanilla and modded ores (via `c:ores` tag and block classification fallback) using an asynchronous background chunk scanner.
- **Storage Tab**: Highlights chests, barrels, shulker boxes, spawners, and other containers with quick filters (`All`, `On`, `Off`, `Contents`, `Chests`, `Shulkers`, `Dungeon`).
- **Storage Item List & Filtering (`Storage → Contents`)**: Browse stored container items and filter Storage ESP to highlight only containers holding specific items.
  - **Singleplayer**: Indexes loaded container block entities live on the integrated server thread.
  - **Multiplayer**: Caches contents from containers as you open them (servers do not send unopened container inventories).
  - **Vertical In-World Lists**: Floating storage labels stack stored items vertically top-to-bottom, combining double chests without duplicates.
- **Blocks Tab**: Search and track any block in the game (`Tracked`, `All Blocks`, `Vanilla`, `Modded`), or add blocks quickly using **`+ Hand`**, **`+ Look`**, or the quick-add keybind.

### Entity & Player ESP
- **Entities Tab**: Track hostile mobs, passive mobs, dropped items, vehicles, misc, and modded entities with optional health display, tracers, and labels.
- **Players Tab**:
  - Box modes: **3D Box**, **2D Box**, or **No Box**.
  - Optional articulated **Skeleton ESP** overlay.
  - Color modes: **Custom**, **Health**, or **Team**, plus optional sneak color and friend list highlighting.
  - Toggleable self-rendering, health, armor, invisible players, tracers, and labels.
- **Spectator Nearby Warning**: Independent, toggleable on-screen alert when a player in Spectator mode enters your configured detection range (`8–256` blocks, default `64`).

### Brightness, Zoom & HUD
- **Brightness / Fullbright**: Built-in toggle and slider (`0%–100%`) independent of X-Ray, supporting both legacy (`<26.1`) and modern (`>=26.1`) lightmap pipelines.
- **Smooth Hold-to-Zoom**: Hold **`C`** (rebindable) to zoom in (`4.0x` default). Scroll up/down while holding the key to zoom farther (up to **`25.0x`**) or closer (down to **`~1.2x`**) without scrolling your hotbar, with automatic mouse sensitivity scaling, a live zoom pill, and a brief one-time join hint.
- **Corner Status HUD**: Displays live counts and active toggles (Ores, Storage, Blocks, Entities, Players, Bright, Zoom) in three selectable styles: **`Card`**, **`Chips`**, and **`Minimal`**.

### Customization & GUI
- **Sodium-Inspired Interface**: Dark translucent tabbed layout with mint accents, instant search (`name` or `mod:id`), ModMenu screen integration on Fabric, and quick footer actions (**`Rescan`**, **`+ Look`**, **`+ Hand`**).
- **Render Modes & Visual Tuning**:
  - Box modes: **`Outline`**, **`Filled`**, **`Both`**, **`Corners`**.
  - Depth modes: **`X-Ray`** (through walls) or **`Depth`** (normal occlusion).
  - Tracer origins: **`Crosshair`** or **`Bottom`**.
  - Per-entry **Color & Style Editor** with SV square, hue bar, R/G/B/A sliders (with scroll-wheel adjustment), hex input, presets, and tracer/label toggles.
- **Session Kill & Config Cleanup**: The **`KILL`** header button (and assignable keybind) immediately disables OreVision for the current session, clears in-memory caches/targets, and deletes the mod's own `config/orevision/` directory.

---

## Default Keybinds

All keybinds can be changed under **Options → Controls → Key Binds → OreVision**.

| Default Key | Action | Translation Key |
| --- | --- | --- |
| **`O`** | Toggle OreVision (Master) | `key.orevision.toggle` |
| **`I`** | Open OreVision GUI | `key.orevision.open` |
| **`C`** | Zoom (Hold & Scroll to Adjust) | `key.orevision.zoom` |
| *Unbound* | Toggle Ore X-Ray | `key.orevision.toggle_ores` |
| *Unbound* | Toggle Storage ESP | `key.orevision.toggle_storage` |
| *Unbound* | Toggle Custom Blocks X-Ray | `key.orevision.toggle_blocks` |
| *Unbound* | Toggle Entity ESP | `key.orevision.toggle_entities` |
| *Unbound* | Toggle Player ESP | `key.orevision.toggle_players` |
| *Unbound* | Toggle Brightness / Fullbright | `key.orevision.toggle_brightness` |
| *Unbound* | Quick Add Block Looking At | `key.orevision.quick_add` |
| *Unbound* | Kill Mod & Delete Config | `key.orevision.kill_mod` |

---

## Configuration

Settings and tracked target lists are automatically saved to:

```text
config/orevision/config.json
```

Legacy `config/orevision/orevision_ores.json` files are automatically migrated when no `config.json` exists.

### Key Settings & Ranges

| Setting | Default | Range |
| --- | --- | --- |
| Scan Radius | `40` | `8` – `96` blocks |
| Storage Radius | `64` | `8` – `128` blocks |
| Entity Range | `128` | `16` – `256` blocks |
| Spectator Warning Range | `64` | `8` – `256` blocks |
| Y-Level Range | `-64` to `320` | `-64` – `320` |
| Max Rendered Blocks | `6000` | `500` – `20000` |
| Scan Interval | `500` ms | `200` – `2500` ms |
| Line Width | `2.0` | `1.0` – `6.0` |
| Fill Opacity | `20%` | `0%` – `100%` |
| Outline Opacity | `95%` | `0%` – `100%` |
| Label Scale | `1.0x` | `0.5x` – `2.0x` |
| Brightness Level | `100%` | `0%` – `100%` |

---

## Building from Source

OreVision uses **Stonecutter `0.10`** with **Gradle `9.9.1`**.

- **JDK 25** is required to run Gradle itself (configured automatically via [`gradle/gradle-daemon-jvm.properties`](gradle/gradle-daemon-jvm.properties)).
- Java 21 is used for `1.21.1` targets; Java 25 is used for `26.1` and `26.3` targets.

```bash
# Build all 6 targets (1.21.1, 26.1, 26.3 × Fabric & NeoForge)
./gradlew build -x test

# Windows (PowerShell / CMD)
.\gradlew.bat build -x test

# Run a specific client target
./gradlew :1.21.1-neoforge:runClient
./gradlew :26.3-fabric:runClient
```

Built JARs are output to:

```text
versions/<mc_version>-<loader>/build/libs/orevision-<loader>-<mod_version>+<mc_version>.jar
```

---

## Community & Support

- **Discord**: Join the community server at [discord.gg/HPWjqGxEkA](https://discord.gg/HPWjqGxEkA)
- **Support Development**: Donations are welcome via [PayPal](https://paypal.me/anoopsinghsisodiya?country.x=IN&locale.x=en_GB) — thank you for helping keep the project going!
- **Sponsor — ZAP-Hosting**: Need a game server? Visit [zap-hosting.com/reggarf](https://zap-hosting.com/reggarf) and use code **`Reggarf-1047`** for **20% off** any order.

---

## License

OreVision is licensed under the [MIT License](LICENSE). Copyright © 2025 **Reggarf**.
