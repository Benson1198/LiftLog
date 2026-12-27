# LiftLog - Progress

Read `CLAUDE.md` first (rules and tech stack), then this file. Update this file and commit after every milestone.

## Current status
- **Phase:** Pre-development. Plan not yet presented or approved.
- **Next action:** Inspect the project, present the plan (architecture, packages, database schema, screens, open decisions), and wait for approval.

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

- [ ] 0. Plan presented and approved
- [ ] 1. Project setup and theme (light, dark, system override, dynamic color)
- [ ] 2. Database and repositories (Room, Hilt)
- [ ] 3. Exercise library
- [ ] 4. Workout logging
- [ ] 5. History
- [ ] 6. Progress charts
- [ ] 7. Body weight
- [ ] 8. Routines
- [ ] 9. PRs
- [ ] 10. Rest timer
- [ ] 11. Backup (Storage Access Framework)
- [ ] 12. Settings
- [ ] 13. Final: debug APK built, path reported, README.md updated

## Decisions
- (none yet; record approved plan decisions here)

## Open questions
- (none yet)

## Log
- 2026-12-27: Environment checked, git repo created, `CLAUDE.md` and `.gitignore` committed and pushed.
