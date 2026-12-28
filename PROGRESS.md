# LiftLog - Progress

Read `CLAUDE.md` first (rules and tech stack), then this file. Update this file and commit after every milestone.

## Current status
- **Phase:** Milestones 1 to 8 done. Plan approved on 2026-12-27.
- **Next action:** Milestone 9: personal records (PR detection and the amber "NEW PR" chip). Epley is in `OneRepMax`; PR logic must count only ticked, non-warm-up sets with reps > 0 and weight > 0 (same rule as Progress). `personal_record` table and `PersonalRecordDao` exist from M2.
- **Verified on emulator (Pixel-style AVD, API 37):** all 5 tabs render correctly in Light and Dark, the theme override works, and it persists after a restart. Default is "System default".
- **Not yet verified:** the fallback palette (only used on Android 11 and below). The API 37 emulator always uses dynamic color, so checking it needs an API 26-30 AVD.
- **Emulator tips:** the AVD is named `Medium_Phone_API_37.0` (not `Medium_Phone`). First boot takes ~3 minutes and the first app launch is slow. Start it with `emulator.exe -avd Medium_Phone_API_37.0`.

## Environment (verified)
- Windows 11, Android Studio with bundled JBR (JDK 25), SDK at `C:\Users\bpxavier\AppData\Local\Android\Sdk`
- Installed: platform android-37.0, build-tools 36.0.0, platform-tools, emulator, API 37 Google Play x86_64 image
- AVD: `Medium_Phone` (API 37.0)
- `ANDROID_HOME` and `platform-tools` on the user PATH are set (open a new terminal to pick them up)
- Known issue: `JAVA_HOME` is JDK 21, but the `java` on PATH is Java 8. Terminal `./gradlew` may need `JAVA_HOME` or PATH fixed.
- `cmdline-tools` (sdkmanager) is not installed

## Repository
- Remote: https://github.com/Benson1198/LiftLog.git (branch `main`)
- Commit email for this repo: benonspx1198@gmail.com

## Milestones
Each milestone ends with `./gradlew assembleDebug` and `./gradlew test` passing, then a commit.

- [x] 0. Plan presented and approved
- [x] 1. Project setup and theme (light, dark, system override, dynamic color)
- [x] 2. Database and repositories (Room, Hilt)
- [x] 3. Exercise library
- [x] 4. Workout logging
- [x] 5. History
- [x] 6. Progress charts
- [x] 7. Body weight
- [x] 8. Routines
- [ ] 9. PRs
- [ ] 10. Rest timer
- [ ] 11. Backup (Storage Access Framework)
- [ ] 12. Settings
- [ ] 13. Final: debug APK built, path reported, README.md updated

## Versions in use (checked 2026-12-27)
- Gradle 9.9.4 (wrapper), AGP 9.5.3 (built-in Kotlin, no `kotlin-android` plugin), Kotlin 2.4.21, KSP 2.3.16
- Hilt 2.61, Compose BOM 2026.12.00, Navigation 2.10.2, DataStore 1.3.0, Lifecycle 2.11.1, Room 2.8.5, Vico 3.4.0
- compileSdk 37.1 (required by Compose 1.13; AGP auto-downloaded the platform), targetSdk 37, minSdk 26
- Kotlin 2.5.0 does NOT work yet: Hilt 2.61 fails on Kotlin 2.5 metadata. Stay on 2.4.x until Hilt supports it.
- Build from terminal: `$env:JAVA_HOME="C:\jdk21.0.11_10"; .\gradlew.bat assembleDebug test`. `local.properties` (gitignored) holds `sdk.dir`.

## Decisions
- Plan approved as presented (package `com.liftlog.app`, single `:app` module, weights stored in kg, warm-ups excluded from PRs and charts, Epley 1RM, +/- step 2.5 kg / 5 lb).
- Decorative icons (empty states, nav icons next to text labels) use `contentDescription = null`; the adjacent text is the accessible name.
- `allowBackup=false` so no cloud auto-backup; backup is the user-driven SAF export only.
- **Design reference (user image, 2026-12-28):** dark charcoal screen, outlined rounded cards, large rounded number fields for KG/REPS, green circular check for a completed set, amber accent for warm-up sets and the "NEW PR" chip, blue circular countdown ring for the rest timer, small uppercase gray labels ("ACTIVE WORKOUT", "SET", "KG", "REPS", "REST"), outlined "Add set" and "Skip" buttons. Fallback palette and `MaterialTheme.extendedColors` (success, warmup, personalRecord) implement this. Use these, never hardcoded colors.
- **Dynamic color (decided 2026-12-28):** opt-in, OFF by default, switch in Settings (shown only on Android 12+). Off = the LiftLog palette from the reference image. `extendedColors` are fixed either way.
- Database: schema v1 (see `app/schemas/`). Weights in kg, dates as epoch days, `Workout.name` added for titles like "Push day", sets are "done" when `completedAt` is set. Preloaded exercises (~100) are inserted in a Room `onCreate` callback and cannot be edited or deleted; custom ones can.
- Room data layer tests need the emulator: `.\gradlew.bat connectedDebugAndroidTest` (60 tests incl. DataStore settings). JVM tests: `.\gradlew.bat test` (179 tests; the DataStore test is on-device because DataStore file replace fails on a Windows JVM).

- **Exercise library (M3):** reached from the list icon in the Workouts top bar (route exercises, bottom bar hidden there). Preloaded exercises are read-only; only custom ones open the edit sheet. Names must be unique (case-insensitive). M4 must reuse the list/filters as a picker.
- **Compose notes (Material3 1.5):** use ememberBottomSheetState(initialValue = Hidden, enabledValues = ...) (not the deprecated ememberModalBottomSheetState), avoid ListItem (deprecated overload), and drive text fields from local state (TextFieldState), not from a database-backed flow: that dropped/reordered typed characters.

- **Workout logging (M4):** Workouts tab has a "Start workout" FAB (becomes "Resume workout" while one is in progress; only one active workout at a time). Active workout screen = header card (state label, name, elapsed clock, date chip), exercise cards with SET / KG(LB) / REPS rows, green check = done, tap the set number to flag a warm-up (amber `W`, working sets renumber 1, 2, 3), "Add set" copies the last set's weight and reps as a working set, set menu = duplicate / note / delete. Weight unit (kg or lb) is a Settings option; storage is always kg (`UnitConverter`). Text fields keep their own `TextFieldState` and save on every change; invalid text is ignored.
- **Navigation results:** the exercise picker (`exercises/pick`) returns its choice through `NavBackStackEntry.savedStateHandle` read in `LiftLogNavHost`. A Hilt ViewModel's own `SavedStateHandle` is a different object, so it never sees that result.
- **Emulator ANR warning:** the first launch after every `install -r` is very slow (up to ~25 s of main-thread work, interpreter mode). Tapping during it triggers a false "LiftLog isn't responding". Wait ~30 s after installing before driving the UI.
- **History (M5):** History tab = Calendar / List toggle. Calendar: month grid (locale first day of week), dot on days with finished workouts, ring on today, filled circle on the selected day, prev/next month, "today" button; the day's workouts are listed under it. List: workouts grouped by month, newest first. Cards show exercises, working sets, volume (in the chosen unit) and duration, with Open and Delete in a menu (delete asks first). Tapping a card opens `workout/{id}` (same screen as logging; for finished workouts the title is "Workout", the clock is fixed, there is no Finish button, and the menu says "Delete workout"). Only finished workouts appear; the in-progress one stays on the Workouts tab. Summaries come from one SQL query (`observeFinishedSummaries`) that counts only working sets with reps > 0.
- **Testing note:** `connectedDebugAndroidTest` uninstalls the app afterwards, wiping its data. After a test run, reinstall and log new workouts by hand before checking History visually. **It runs on every connected device**: with the user's phone paired over Wi-Fi it also wiped the phone's install (2026-12-29). Always pin the emulator: `$env:ANDROID_SERIAL = 'emulator-5554'` before the Gradle task, and use `adb -s <serial>` for installs when two devices are listed.
- **Shared test fakes:** `app/src/test/.../testing/Fakes.kt` has `FakeClock`, `FakeSettingsRepository` and `UnsupportedWorkoutRepository` (extend it and override only what a test needs).
- **Progress (M6):** Progress tab = exercise selector (most recently trained first), metric chips (Max weight / Est. 1RM / Volume), range selector (1M / 3M / 6M / All), a card with Best and Latest and a Vico line chart. One point per day: max weight, best Epley 1RM (`OneRepMax.epley`; 1 rep = the weight, `w * (1 + reps / 30)` otherwise) or sum of weight x reps. Only working sets (no warm-ups) with reps > 0 and weight > 0 count, so pure bodyweight exercises with no added weight do not chart. Sets from an unfinished workout are included. The Y axis fits the data (never below 0) and snaps to round numbers (`chartYRange`).
- **Vico 3.4.0 API notes** (differs from 2.x docs): package `com.patrykandpatrick.vico.compose.cartesian...`; colors are `Fill(color)` (no `fill()` helper); a point is `LineCartesianLayer.Point(component)`; use `lineModel { series(x, y) }` (`lineSeries` is deprecated); theme via `ProvideVicoTheme(rememberM3VicoTheme())`; fixed Y range via `CartesianLayerRangeProvider.fixed(minY, maxY)`. A date label can clip as "Nov ..." when Y labels are wide (cosmetic, left as is).
- **Tooling:** PowerShell 5.1 `Set-Content -Encoding utf8` writes a BOM, which breaks `libs.versions.toml`. Edit with the Edit tool or `[IO.File]::WriteAllText(path, text, New-Object Text.UTF8Encoding($false))`.
- **Seeding chart data on the emulator:** `tools/seed_history.py` fills a pulled copy of `liftlog.db` with 14 weekly workouts (bench and squat). Steps: launch the app once so the DB exists, `adb shell am force-stop`, pull `databases/liftlog.db` (+ `-wal`, `-shm`) with `adb exec-out run-as com.liftlog.app cat`, run `py -3 -I tools\seed_history.py <db> <today>` (`python` is a broken Store stub here), push the main file back with `adb push` to `/data/local/tmp` then `run-as ... cp`, and delete the old `-wal`/`-shm` on the device. The script also adds 12 weekly body-weight readings. Check the pulled file is not tiny before pushing it back: a fresh DB keeps its data in `liftlog.db-wal`, so pull all three files into one folder, seed there, run `PRAGMA wal_checkpoint(TRUNCATE)` with `py -3`, and push only the merged `liftlog.db`. Take screenshots with `cmd /c "adb exec-out screencap -p > file.png"` (PowerShell `>` corrupts the PNG).
- **Body weight (M7):** Body tab = card with range selector (1M / 3M / 6M / All, default All), Latest and Change (last minus first in the range, real minus sign), a line chart, then a list of readings, newest first. "Log weight" FAB and tapping a row open one bottom sheet (date chip with a picker that blocks future dates, weight field in the chosen unit, Delete with confirmation when editing). One reading per day: logging on a day that has one shows a notice and replaces it; moving a reading to a date that has one replaces that one (`BodyWeightDao.save`, one transaction). Weight must be above 0 and at most 700 kg (converted from lb first). The chart (`ui/components/DateLineChart`) and range selector (`RangeSelector`) are shared with Progress. The chart fits all points to the width with scroll and zoom off (Vico's default hid the newest readings off-screen).
- **Only ticked sets count (decided 2026-12-28):** volume, set counts (History cards and the Workouts tab), the Progress charts and the Progress exercise list use only working sets that are ticked as done (`completedAt IS NOT NULL`), with reps > 0 (and weight > 0 for charts). Warm-ups never count. Typing a set without ticking it leaves it out; unticking removes it again. This supersedes the "Sets from an unfinished workout are included" and "counts only working sets with reps > 0" remarks above (an in-progress workout's ticked sets still chart). **M9 (PR detection) must use the same rule.** The SQL is in `WorkoutDao.observeFinishedSummaries` and `ProgressDao`.
- **Routines (M8):** the Workouts tab has a "Routines" section under the active-workout card: a card per routine (name, "N exercises · M sets", exercise names, a **Start** button; tap the card to edit) and a "New routine" button. While a workout is in progress Start is disabled with a note. Starting a routine creates a workout named after the routine with its exercises in order and **target sets as empty working sets (0 kg, 0 reps, not ticked)**; no weights are prefilled from history (possible later improvement, not in the spec). Routine editor (`routine/{id}`, id 0 = new): name field (max 60 characters, a name is required), exercises with a target-sets stepper (1 to 20, default 3), move up/down, remove, Add exercise via the existing picker, at least one exercise required, Save; the draft is only written on Save, and Back with unsaved changes asks "Discard changes?". Existing routines have Delete in the overflow menu (confirmation; workouts already logged from it are kept, their routine link becomes null). "Save as routine" is in the workout menu (active or finished) and uses the workout name as the suggested name; its target sets are the non-warm-up set counts, capped at 20. Routine names may repeat (no uniqueness rule was asked for). `RoutineRepository.updateRoutine` replaces name and exercises in one transaction.
- **Review of M1 to M6 (2026-12-28, independent read-only review, each finding checked before fixing):** no high-severity bugs. Fixed: double taps could start two workouts or finish twice (`insertUnlessActive`, `starting` / `leaving` flags, `launchSingleTop`); calendar day cells and the workout name were under 48dp; weight and reps edits are judged separately and capped (100,000 and 10,000); `%` and `_` in search no longer act as wildcards; duplicate exercise name check is Unicode case-insensitive; the exercise name field keeps its own `TextFieldState`; Workouts tab and History count sets the same way.

## Open questions
- Low priority, not fixed: after midnight `HistoryViewModel` / `ProgressViewModel` keep the old "today" until the next data change, and `ActiveWorkoutScreen` reads the date once; chart X labels have no year on multi-year ranges; search is ASCII-case-insensitive only.

## Log
- 2026-12-27: Environment checked, git repo created, `CLAUDE.md` and `.gitignore` committed and pushed.
- 2026-12-27: M1 done. Gradle project, version catalog, Hilt, DataStore theme setting (System/Light/Dark), M3 light/dark + dynamic color, bottom-nav shell with empty states, Settings theme picker. `assembleDebug` and `test` pass (3 tests). Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
- 2026-12-28: M2 done. Room schema v1 (exercise, workout, workout_exercise, workout_set, routine, routine_exercise, body_weight, personal_record), DAOs, seed of ~100 exercises, domain models, repositories (exercise, workout, routine, body weight, settings) wired with Hilt, theme restyled to the reference image. `assembleDebug` and `test` pass (7), `connectedDebugAndroidTest` passes (27) on the API 37 emulator.
- 2026-12-28: Dynamic color is now an opt-in setting (off by default) stored in DataStore; Settings switch added; verified on emulator in light and dark. Tests: 7 JVM, 30 on device, all passing.
- 2026-12-28: M3 done. Exercise library screens: grouped sticky-header list, search, muscle-group and equipment filter chips, empty state with Clear filters, add/edit/delete custom exercises in a bottom sheet with validation. Tests: 19 JVM, 32 on device, all passing. Checked on emulator in light and dark.
- 2026-12-28: M4 done. Start/resume/finish/discard workouts, exercise picker, set logging (weight, reps, warm-up flag, done check, notes, duplicate, delete), kg/lb setting with conversion, elapsed clock, date change. 60 JVM + 35 device tests pass. Checked on emulator in light and dark.
- 2026-12-28: M5 done. History tab with calendar and list views, workout summary cards, open and delete, finished-workout wording in the workout screen. 77 JVM + 37 device tests pass. Checked on emulator in light and dark.
- 2026-12-28: M6 done. Progress tab with Vico charts, Epley 1RM, range filter, round-number axis. 109 JVM + 39 device tests pass. Checked on the emulator in light and dark with seeded data.
- 2026-12-28: M7 done. Body tab (trend chart, latest, change, readings list, log / edit / delete sheet, replace-on-same-date, kg and lb), shared date line chart and range selector, plus the fixes from the review of M1 to M6. 144 JVM + 50 device tests pass. Checked on the emulator in light and dark, kg and lb: Body (log, replace notice, edit, delete), History calendar, Progress.
- 2026-12-28: Only ticked sets now count in volume, set counts, History and Progress (user decision). 144 JVM + 51 device tests pass; seeded history still shows correct counts on the emulator.
- 2026-12-29: M8 done. Routines section on the Workouts tab, routine editor (create, edit, reorder, target sets, delete, discard prompt), start a workout from a routine (named, with target sets), save a workout as a routine. 179 JVM + 60 device tests pass (device tests ran on both the emulator and the phone). Checked on the emulator in light and dark: empty state, validation errors, picker round trip, start, disabled Start during a workout, discard prompt, delete confirmation, Save as routine snackbar. Incident: the connected tests uninstalled LiftLog from the user's paired phone too (see Testing note); the app was reinstalled but anything logged on the phone was lost.
