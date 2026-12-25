# GateLab — Offline Logic Gate Simulator

**Created by Nikesh Thapamagar**

GateLab is a 100% offline Android Logic Gate Simulator built with Kotlin, Jetpack Compose, Material Design 3, and Room local storage. It requires no backend, login, external APIs, or CDN files.

## Why `app-debug.apk` isn't in the Code section

Generated build outputs inside `build/` folders (including `app/build/outputs/apk/debug/app-debug.apk`) are ignored by Git and hidden from the Code file explorer. Use any of the three options below to get the installable debug APK.

---

## How to Get the Debug APK

### Option 1 — Direct Download from AI Studio (Fastest)
1. Open the **Settings** menu in AI Studio (not the Code file explorer).
2. Choose the **APK / AAB** export option to download the compiled debug APK.

### Option 2 — Automated GitHub Actions Build (Recommended for Repeat Builds)
1. Push this project to a GitHub repository.
2. Open the **Actions** tab on GitHub.
3. Select the **Build Debug APK** workflow (runs automatically on push to `main`/`master`, or trigger it manually via **Run workflow**).
4. Once green, download the **`GateLab-debug-apk`** artifact ZIP and extract **`app-debug.apk`**.

*(The workflow automatically restores `debug.keystore` from `debug.keystore.base64`, runs the unit tests, and builds `:app:assembleDebug`.)*

### Option 3 — Build Locally in Android Studio or Terminal
1. Export the project as a ZIP (or clone from GitHub) and extract it.
2. Ensure `debug.keystore` exists at the project root:
   - **macOS / Linux**:
     ```bash
     base64 -d debug.keystore.base64 > debug.keystore
     ```
   - **Windows (PowerShell)**:
     ```powershell
     [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content -Raw debug.keystore.base64)))
     ```
3. Build the debug APK:
   - **Android Studio**: Open the project, then choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
   - **Terminal**:
     ```bash
     ./gradlew :app:assembleDebug
     ```
4. Your APK will be saved at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Installing the Debug APK on an Android Phone

1. Transfer `app-debug.apk` to your Android device (USB, Drive, or messaging app).
2. Tap the file on your phone.
3. If prompted, allow **Install unknown apps** for your file manager or browser.
4. Tap **Install**, then launch **GateLab**.

---

## Running Unit Tests

All logic gates, combinational blocks, flip-flops, oscillation detection, truth tables, Boolean expression parsing/generation, and Karnaugh map simplification are covered by pure JUnit tests:

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.LogicGatesTest" --tests "com.example.SimulationEngineTest"
```

## Architecture Highlights

- **Pure Kotlin Simulation Engine** (`engine/`): Completely decoupled from Android/Compose UI, with bounded relaxation and cycle detection to warn on oscillating feedback loops without freezing.
- **Standard ANSI/IEEE Rendering**: Shared Canvas renderer powers live simulation, component palette previews, Learn cards, and offline PNG schematic export.
- **Device-Local Storage**: Room database + offline JSON import/export + FileProvider PNG/JSON sharing.
