# LiftLog

A native Android workout logger in the style of FitNotes. Material 3, light and dark themes, and everything stays on your phone: no ads, no analytics, no network (the app does not even request the `INTERNET` permission).

<p>
  <img src="docs/screenshots/workout.png" width="150" alt="Active workout with last-time hints">
  <img src="docs/screenshots/exercise.png" width="150" alt="Exercise page with bests, trend and history">
  <img src="docs/screenshots/muscle-groups.png" width="150" alt="Muscle groups with body icons">
  <img src="docs/screenshots/progress.png" width="150" alt="Progress chart">
  <img src="docs/screenshots/workout-dark.png" width="150" alt="Dark theme">
  <img src="docs/screenshots/history-dark.png" width="150" alt="History calendar, dark theme">
</p>

## Download

[**LiftLog.apk**](LiftLog.apk) is a release build (v0.1.0) you can install directly. On the phone, open the file and allow "Install unknown apps" for your browser or file manager when asked. Android may show a Play Protect notice because the app is not from the Play Store.

## Features

- **Logging**: workouts, exercises, sets (weight, reps, warm-up, notes), tick sets as you go, rest timer, undo for a deleted set. Cardio logs time, distance and calories; jump rope logs time and skips.
- **Faster starts**: last-time hints that prefill new sets, Repeat last workout, routines, a "This week" card, search and Recent when picking an exercise.
- **Exercise library**: about 100 exercises plus your own, grouped by muscle (add, rename or delete your own groups).
- **Exercise page**: personal bests, a trend chart and full history for each exercise.
- **History, Progress, Body**: calendar and list of workouts (copy a workout or save it as a routine), charts for max weight, estimated 1RM (Epley) and volume, and body weight.
- **Personal records**: heaviest weight, best 1RM and most reps at a weight, flagged as you tick sets.
- **Backup**: export and restore everything as one JSON file through the system file picker.
- **Settings**: Light / Dark / System theme, optional dynamic color, true black dark theme, kg / lb, workout time, rest timer.

Only sets ticked as done count toward volume, history, progress and records. Weights are stored in kg and converted for display.

## Build and run

Needs Android Studio with SDK platform 37 and JDK 21 (`JAVA_HOME` for command-line builds). Android Studio creates `local.properties` with your SDK path.

```powershell
$env:JAVA_HOME = 'C:\jdk21.0.11_10'   # your JDK 21
.\gradlew.bat assembleDebug           # use ./gradlew on macOS and Linux
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

The APK is at `app\build\outputs\apk\debug\app-debug.apk`. The first launch after an install can take a while on an emulator.

## Tests

```powershell
.\gradlew.bat test                                   # 302 JVM tests
$env:ANDROID_SERIAL = 'emulator-5554'                # pin one device first
.\gradlew.bat connectedDebugAndroidTest              # 116 device tests (Room, DataStore, backup)
```

**Warning:** `connectedDebugAndroidTest` runs on every connected device and uninstalls the app afterwards, which erases its data. Always pin an emulator with `ANDROID_SERIAL` and do not leave your own phone connected.

## Tech stack

Kotlin, Jetpack Compose (Material 3), MVVM with repositories, Coroutines and Flow, Room, Hilt, Navigation Compose, DataStore, Vico charts. Min SDK 26, compile SDK 37.1. One `:app` module (`com.liftlog.app`, split into `data`, `domain`, `ui`, `di`); versions in `gradle/libs.versions.toml`.

## Backup format

One JSON file (`format: "liftlog-backup"`, `version: 1`) with exercises, routines, workouts, sets, body weights and records. Restore replaces all data after a confirmation, and the file is fully validated first, so a bad or newer-version file changes nothing. App settings are not included.

## Not built

A rest-timer notification (needs the notification permission and a foreground service; the timer vibrates instead), CSV export, a records screen, and settings in backups.

## Known limitations

- Only tested on an API 37 emulator and one phone; nothing on Android 11 or below.
- A screen left open past midnight keeps showing the old date until you leave and return.
- Exercise search ignores case for ASCII letters only.
