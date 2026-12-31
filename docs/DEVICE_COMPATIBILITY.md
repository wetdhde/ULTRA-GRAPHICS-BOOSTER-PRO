# Device Compatibility Report

## Primary Reference Target

| Property | Specification | App Handling |
| --- | --- | --- |
| Device | Xiaomi Redmi Pad 2 | Explicitly matched via hardware/display profile heuristics (no spoofing) |
| OS | Android 16 (API 36) | Native `compileSdk = 36`, `targetSdk = 36`, `minSdk = 29` (Android 10+) |
| SoC | MediaTek Helio G100 | Detected via `Build.SOC_MODEL` / `/proc/cpuinfo` |
| GPU | Mali-G57 MC2 | Classified as `MIDRANGE` tier by `RecommendationEngine` |
| RAM | 8 GB | Measured live via `ActivityManager.MemoryInfo` |
| Display | 2560 × 1600 (16:10) | Detected via `WindowManager.maximumWindowMetrics` |
| ABI | ARM64 (`arm64-v8a`) | Pure Kotlin/Compose APK; runs natively on ARM64 without emulated blobs |

### Recommended Baseline on Redmi Pad 2 (Mali-G57 MC2 / 2560×1600)

- **Balanced / Competitive Preset (`MEDIUM`)**: ~75% render scale (`1920×1200`), 60 FPS target, Medium textures, Low shadows, Low AA.
- **Warning Behavior**: Selecting `ULTRA` at 95–100% scale (`2560×1600`) triggers a `CRITICAL` compatibility warning explaining potential frame drops and thermal throttling on Mali-G57 MC2.
- **Refresh Rate Protection**: Requesting 90/120 FPS above the panel's maximum detected `Display.Mode` refresh rate produces an immediate warning.

## General Android Support

- **Minimum Version**: Android 10 (API 29) — supports `PowerManager.currentThermalStatus`, Scoped Storage, and SAF.
- **Android 12+ (API 31+)**: Enables `GameManager` API and ADPF (`PerformanceHintManager`) capability checks.
- **Android 13+ (API 33+)**: Uses `PackageManager.ApplicationInfoFlags`, runtime `POST_NOTIFICATIONS` prompt for the optional overlay service notification.
- **Android 14–16 (API 34–36)**: Declares `FOREGROUND_SERVICE_SPECIAL_USE` with required `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` metadata.

## Known OS / Security Boundaries

| Metric / Feature | Behavior on Standard Unrooted Devices |
| --- | --- |
| Third-party game internal files | **Never modified** (blocked by Android sandbox & anti-cheat policies). |
| Third-party game SurfaceFlinger FPS | Not accessible to standard apps without ADB/system privileges. UI/overlay pacing via `Choreographer` is clearly labeled. |
| CPU load via `/proc/stat` | Read when permitted; gracefully displays `"Restricted by OS"` when SELinux blocks access. |
| `GameManager.getGameMode(pkg)` | Requires privileged permission for other apps; safely wrapped and reported as `"OS Managed"` when restricted. |
