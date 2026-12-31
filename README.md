# ULTRA GRAPHICS BOOSTER PRO

**Universal Android Graphics Configuration Manager** — Built with Kotlin, Jetpack Compose, Material 3, MVVM, Room, DataStore, and official Android APIs.

> **Honesty & Safety Commitment:** This app is a **real** external graphics configuration manager and hardware telemetry tool. It **never** claims fake GPU overclocking, fake RAM cleaning, fake FPS boosting, root requirements, anti-cheat bypass, or modification of protected game files.

## Primary Target Device

- **Xiaomi Redmi Pad 2** (Android 16 / API 36, MediaTek Helio G100, Mali-G57 MC2 GPU, 8 GB RAM, 2560×1600, ARM64)
- Supports all Android phones and tablets running **Android 10 (API 29) through Android 16 (API 36)**.

## Features

1. **Home Dashboard** — OLED black + red & blue neon gaming interface with live gauges (Choreographer UI FPS, RAM %, battery temp °C), quick actions, game carousel, and recent session summary.
2. **Installed Games (Universal Detection)** — Automatic `PackageManager` scanning (`CATEGORY_GAME`, legacy `FLAG_IS_GAME`, plus a curated catalog covering Warzone Mobile, COD Mobile, PUBG Mobile, PUBG: New State, Fortnite, Free Fire / MAX, Minecraft, GTA San Andreas, Genshin Impact, and more).
3. **Graphics Settings Manager** — Per-game or global recommendation profiles (`LOW`, `MEDIUM`, `HIGH`, `ULTRA`, `CUSTOM`), resolution scaling calculator, frame-rate targets, texture/shadow/AA/effects recommendations, Game Mode preference, ADPF toggle, and **live unsupported-setting warnings**.
4. **Device GPU Analyzer** — Offscreen EGL/OpenGL ES query (vendor, renderer, GLES version, GLSL, extensions), Vulkan version/level, CPU model/cores/ABI/clock, RAM, display resolution & supported refresh rates, thermal status, battery temperature, and Redmi Pad 2 reference comparison.
5. **FPS & Performance Monitor** — Live sparkline charts, session timer, thermal warning alerts, user-approved **Floating Overlay HUD** (`SYSTEM_ALERT_WINDOW`), and a real multi-core CPU + live frame-pacing **Benchmark Engine**.
6. **Custom Profiles & JSON SAF** — Full Room-backed CRUD (create, edit, duplicate, reset, delete) plus **Storage Access Framework** JSON export & import with strict schema validation.
7. **Performance History** — Saved gaming sessions and benchmark runs with KPI summaries.
8. **Localization & Responsive Layout** — Instant **English / العربية (Full RTL)** switching and automatic **Tablet NavigationRail** (≥840dp) vs **Phone NavigationBar**.

## Why `QUERY_ALL_PACKAGES` Is Declared

Because this is a universal GitHub APK game manager, `QUERY_ALL_PACKAGES` enables `PackageManager` to discover games across all categories and third-party stores on Android 11+. Standard launcher `<queries>` are also included.

## Quick Build

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

See [docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md) and [docs/DEVICE_COMPATIBILITY.md](docs/DEVICE_COMPATIBILITY.md).

## License

MIT License — see [LICENSE](LICENSE).
