# Question Timer — Android App

Lightweight, 100% offline Android stopwatch app built with Kotlin, Jetpack Compose, Material 3, Room, and MVVM to track individual question-solving time during competitive exam preparation (SSC CGL, SSC CHSL, Railway, Banking).

## Centralized Versioning

All application version metadata lives in [`version.properties`](./version.properties):

```properties
APP_NAME=Question Timer
APPLICATION_ID=com.questiontimer.app
VERSION_NAME=1.0.0
VERSION_CODE=1
MIN_SDK=26
TARGET_SDK=34
COMPILE_SDK=34
```

[`app/build.gradle.kts`](./app/build.gradle.kts) reads this file automatically and exposes `BuildConfig.VERSION_NAME` and `BuildConfig.VERSION_CODE`.

## Architecture

- **UI**: Jetpack Compose + Material 3 (`DashboardScreen`, `HistoryScreen`, `StatisticsScreen`, `SettingsScreen`)
- **State / Architecture**: MVVM with `AndroidViewModel`, `StateFlow`, and `Flow`
- **Persistence**: Room (`QuestionTimerDatabase`, `SessionEntity`, `SessionDao`) + DataStore Preferences (`PreferencesManager`)
- **Timing Engine**: `TimerEngine` powered by `SystemClock.elapsedRealtime()` for monotonic accuracy across app switches and screen locks, protected by an arming grace period and atomic transitions to prevent accidental double recording.
- **Floating Overlay**: `FloatingTimerService` (Foreground Service `specialUse`) rendering a theme-aware draggable START/STOP pill over other apps.
- **Tap-Anywhere Auto-Stop**: Combines `WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH` (`ACTION_OUTSIDE`) with an optional, consent-gated `QuestionTimerAccessibilityService` (`android:canRetrieveWindowContent="false"` — never reads screen text or passwords).

## Building Locally

1. Ensure JDK 17 and Android SDK (API 34) are installed and `ANDROID_HOME` (or `local.properties`) is configured.
2. Run unit tests:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
3. Build release APK:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
   The release APK is generated under `app/build/outputs/apk/release/`.
