# Build & Release Instructions

## Requirements

- JDK 17 or JDK 21 (Temurin recommended)
- Android SDK Platform 36 (Android 16)
- Android SDK Build-Tools 35.0.0
- Android Studio Ladybug / Meerkat+ (optional for GUI builds)

## Debug Build

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

Output APK:
`app/build/outputs/apk/debug/app-debug.apk`

## Signed Release Build

1. Generate a release keystore (store it safely **outside** Git):
   ```bash
   keytool -genkey -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias ugbpro
   ```
2. Build release APK (R8 minification + resource shrinking enabled):
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. Sign with `apksigner` (from `build-tools/35.0.0`):
   ```bash
   apksigner sign --ks release.jks --ks-key-alias ugbpro \
     --out app-release-signed.apk \
     app/build/outputs/apk/release/app-release-unsigned.apk
   ```
4. Verify signature:
   ```bash
   apksigner verify --verbose app-release-signed.apk
   ```
5. Check APK ABI & metadata:
   ```bash
   aapt dump badging app-release-signed.apk | head -n 20
   ```

## Instrumentation Tests (Device or Emulator)

```bash
./gradlew :app:connectedDebugAndroidTest
```
