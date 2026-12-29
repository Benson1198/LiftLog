# LiftLog

A native Android workout logger in the style of FitNotes, with a Material 3 UI, full light and dark themes, and all data kept on the device. No ads, no analytics, no network access (the app does not even request the `INTERNET` permission).

## Features

- **Exercise library**: about 100 preloaded exercises plus your own custom ones, browsed by muscle group (add your own groups), with equipment filters and search inside each group. Cardio exercises log time, distance and calories (jump rope: time and skips) instead of weight and reps, and your own exercises can pick what they log.
- **Workout logging**: start a workout, add exercises, log sets (weight, reps, warm-up flag, notes), tick sets off as you go.
- **History**: calendar and list views of finished workouts, with volume and set counts (and duration, if you switch Workout time on). The three-dots menu on a workout offers **Copy workout** (pick a day in a pop-up calendar and the copy is made), **Save as routine** and Delete.
- **Progress charts**: max weight, estimated 1RM (Epley) or volume per exercise over 1M / 3M / 6M / all time.
- **Body weight**: log readings and chart them.
- **Routines**: save a workout as a routine, or build one, and start it in one tap.
- **Personal records**: heaviest weight, best estimated 1RM and most reps at a weight are detected as you tick sets, with a "NEW PR" chip.
- **Rest timer**: a countdown starts when you tick a set, with -15 / +15 / Skip and a vibration alert.
- **Backup and restore**: export everything to one JSON file and restore it, through the system file picker.
- **Last time**: each exercise shows what you did last time, and new sets start from those numbers.
- **Quick starts**: a "This week" card (workouts, sets, week streak), **Repeat last workout**, a Recent strip and search when choosing an exercise.
- **Exercise page**: tap an exercise (in the library, or its name during a workout) for personal bests, a trend chart and every workout it was in, for strength and cardio.
- **Finish summary and undo**: a "Workout complete" summary with any records, and an Undo for a deleted set.
- **Muscle groups**: a body figure per group with the trained muscle highlighted, in the group's color, and rename or delete the groups you added.
- **Startup animation**: a short barbell-and-name animation each time the app starts (tap to skip), and a redesigned app icon.
- **Welcome screen** on first launch (unit and theme).
- **Settings**: theme, dynamic color, kg / lb, workout time (off by default), rest timer. Includes a **True black dark theme** option for OLED screens.

Only sets that are ticked as done count toward volume, set counts, History, Progress and personal records. A copied workout starts with its sets un-ticked, so it adds nothing until you tick them. Weights are stored in kg and converted for display.

## Tech stack

Kotlin, Jetpack Compose with Material 3, MVVM with a repository layer, Coroutines and Flow, Room, Hilt, Navigation Compose, DataStore, Vico charts. Min SDK 26, compile SDK 37.1, target SDK 37. Single `:app` module, package `com.liftlog.app`, split into `data`, `domain`, `ui` and `di`. Versions are in `gradle/libs.versions.toml`.

## Setup

You need:

- Android Studio (recent stable) with the Android SDK platform 37 installed. Gradle downloads the rest.
- JDK 21. Android Studio's bundled JBR works; for command-line builds point `JAVA_HOME` at a JDK 21.
- `local.properties` in the project root with your SDK path (Android Studio creates it when you open the project):

  ```properties
  sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
  ```

## Building and running

Build the debug APK from the project root (PowerShell on Windows; use `./gradlew` on macOS and Linux):

```powershell
$env:JAVA_HOME = 'C:\jdk21.0.11_10'   # your JDK 21 path
.\gradlew.bat assembleDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

To run it, either press Run in Android Studio, or install the APK on an emulator or a phone with USB debugging:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Note: the first launch after every install is slow (up to about 30 seconds on an emulator). Give it a moment before tapping.

## Switching themes

Open the **Settings** tab, **Appearance** section:

- **Theme**: System default (the default), Light or Dark. The choice is saved and survives restarts.
- **True black dark theme**: off by default. Makes the dark theme's background pure black (it has no effect in light mode).
- **Dynamic color** (Android 12 and up only): off by default. When on, the app takes its colors from your wallpaper. When off, the LiftLog palette is used, and that palette is also what Android 11 and below always get.

Success green, warm-up amber, the PR chip and similar accents are fixed colors and do not change with dynamic color.

## Running the tests

JVM unit tests (ViewModels, 1RM, PR detection, unit conversion, rest timer, and so on):

```powershell
.\gradlew.bat test
```

Device tests (Room DAOs on an in-memory database, DataStore settings, backup codec and restore) need an emulator or phone:

```powershell
$env:ANDROID_SERIAL = 'emulator-5554'   # pin the device, see the warning below
.\gradlew.bat connectedDebugAndroidTest
```

**Warning:** `connectedDebugAndroidTest` runs on every connected device and uninstalls the app from each one afterwards, which erases the app's data. Always pin a single emulator with `ANDROID_SERIAL` (check `adb devices`) and never leave your own phone connected while you run it.

Current results: 302 JVM tests and 116 device tests, all passing.

## Backup format

Settings, **Backup**, **Export backup** writes one JSON file (suggested name `liftlog-backup-YYYY-MM-DD.json`) through the Storage Access Framework, so the app needs no storage permission. The file holds exercises (including the preloaded ones), routines, workouts, sets, body weights and personal records, with a `format` marker (`liftlog-backup`) and a `version` (currently 1).

**Restore from backup** replaces all current data (it is not a merge) after a confirmation. The file is fully validated before anything is changed, so a bad or newer-version file leaves your data untouched. App settings (theme, unit, rest timer) are not part of the backup.

## Not built

These were left out because they were outside the spec or need a decision first:

- A rest-timer notification (needs the runtime notification permission and a foreground service; the timer vibrates instead and keeps running while the app is in the background, but not if Android kills the process).
- CSV export (JSON round-trips everything; CSV would be lossy and export-only).
- A records screen, prefilling routine sets from past weights, and including settings in backups.

## Known limitations

- The app has only been run on an API 37 emulator. The LiftLog palette is what you see with dynamic color off, so it has been checked in light and dark, but no device running Android 11 or below (API 26 to 30) was available to test on.
- The "today" date is read when a screen is opened, so a screen left open past midnight keeps showing the old day until you leave and return.
- Exercise search is case-insensitive for ASCII letters only.

## Project notes

`CLAUDE.md` holds the project rules and `PROGRESS.md` the milestone log and design decisions. `tools/seed_history.py` fills a copy of the database with sample history for screenshots and chart checks.
