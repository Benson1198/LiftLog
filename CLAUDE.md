# LiftLog - Project Instructions for Claude Code

## Project overview
LiftLog is a native Android workout logging app (FitNotes-style) with a modern Material 3 UI, full light and dark themes, and all data stored on-device.

## Tech stack (do not deviate without asking)
- Kotlin only, no Java
- Jetpack Compose with Material 3
- MVVM with a repository layer, Kotlin Coroutines and Flow
- Room for the database
- Hilt for dependency injection
- Navigation Compose for navigation
- DataStore for preferences
- Vico for charts (custom Compose Canvas as fallback)
- Min SDK 26, target and compile against the latest stable SDK
- Gradle Kotlin DSL with a version catalog at gradle/libs.versions.toml

## Architecture rules
- Separate data, domain, and UI layers under distinct packages
- ViewModels must not reference Android UI types (no Context leaks, no Composables)
- Repositories are the only source of data for ViewModels
- Use sealed UI state classes for each screen
- Keep Composables stateless where practical; hoist state to ViewModels

## Theming rules
- Material 3 color schemes for both light and dark
- Default to system theme, with a manual override (System / Light / Dark) stored in DataStore
- Dynamic color on Android 12+, with a fallback palette
- Every screen and chart must be checked in both themes for contrast
- Never hardcode colors in Composables; use MaterialTheme.colorScheme

## Code standards
- No hardcoded user-facing strings; put them in res/values/strings.xml
- No deprecated APIs when a current alternative exists
- Use consistent 8dp spacing and minimum 48dp touch targets
- Provide contentDescription for all icons and images
- Keep files focused; split large files by responsibility

## Privacy and networking
- No ads, no analytics, no network calls
- All data stays on the device
- Backup uses the Storage Access Framework; do not request broad storage permissions

## Testing requirements
- Unit tests for: 1RM calculation (Epley), PR detection, unit conversion (kg/lb)
- Room DAO tests using an in-memory database
- Run ./gradlew test after each milestone and fix failures before continuing

## Workflow rules
- Before writing feature code, inspect the project and present a plan (architecture, packages, database schema, screens, open decisions). Wait for approval.
- Build in milestones: setup and theme, database and repositories, exercise library, workout logging, history, progress charts, body weight, routines, PRs, rest timer, backup, settings.
- After each milestone, run ./gradlew assembleDebug and ./gradlew test and fix errors before moving on.
- If a dependency version is uncertain, check the current stable version rather than guessing.
- Keep changes small and commit to Git after each working milestone with a clear message.
- When finished, produce a debug APK, report its path, and update README.md (setup, running, switching themes, running tests).

## Things to avoid
- Do not add features outside the spec without asking
- Do not delete user data code paths or migrations without asking
- Do not change the tech stack silently
