# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

EVOLVE: Android app (Kotlin + Jetpack Compose, Material 3) for strength training — weekly plans, guided workout sessions, progress stats. Single Gradle module `app`, package `com.evolve.app`, minSdk 26 / targetSdk 34. All user-facing text and docs are in Spanish (Mexico); keep new UI strings, README edits and commit messages in Spanish (commits follow `feat(area): ...` / `docs: ...`).

The backend is a separate repo (Render deployment); the exact API contract is in `GUIA-API-EVOLVE.md` (the code of the backend wins if they disagree). `context/backend-api.md` holds additional backend reference.

## Commands

Requires **JDK 17** (Gradle 8.7 fails on newer than 21 and on Windows' default JRE 8) and `local.properties` with `sdk.dir`.

```bash
gradlew.bat assembleDebug          # build APK -> app/build/outputs/apk/debug/
gradlew.bat testDebugUnitTest      # all unit tests
gradlew.bat testDebugUnitTest --tests "com.evolve.app.TokenAuthenticatorTest"   # one test class
```

Only unit tests exist (`TokenAuthenticatorTest`, using `MockWebServer`); no lint/format tooling is configured.

## Architecture

Layers under `app/src/main/java/com/evolve/app/`:

- `EvolveApplication` builds the single `AppContainer` (process-wide DI by hand, no Hilt) and configures Coil (with GIF support for exercise animations).
- `EvolveApp` decides splash / auth / main navigation based on `SessionManager` state.
- `data/api/` — Retrofit + OkHttp + kotlinx.serialization. `ApiClient` wires two Retrofit instances: a plain one used only for token refresh (no authenticator, so refresh can't recurse) and the main one with `AuthInterceptor` + `TokenAuthenticator` (single-flight refresh on 401). `ApiConfig.kt` holds `API_BASE_URL`. `ApiError` normalizes failures.
- `data/EvolveRepository` is the only class that talks to the API; UI never touches Retrofit directly. `SessionManager` handles bootstrap/login/register/logout; `TokenStore` (`EncryptedTokenStore`) keeps tokens in EncryptedSharedPreferences.
- `ui/screens/` (auth, planes, editor, entrenamiento, ejercicios, progreso, perfil) + `ui/components/` + `navigation/` (five bottom tabs plus editor/training routes).

## Behaviours that are easy to break

- **Render free tier sleeps**: first request can take ~60 s. Read timeout is 90 s (`ApiClient.baseClient`); on network failure / waking server the session must be **kept**, not logged out. Only a definitive 401 after refresh logs out.
- API envelope quirk: `register`, `login`, `refresh` return tokens at the JSON root; everything else is wrapped in `{ "data": ... }`, errors in `{ "error": {...} }`.
- Muscle names and weekdays arrive in English from the API and are translated in `ui/ExerciseLabels.kt`. Exercise IDs are 4-digit strings; other IDs are UUIDs.
- Deleting a plan must not lose already-recorded workouts; an in-progress workout can be resumed after the app is closed.
- Manifest has `allowBackup=false` deliberately so encrypted tokens don't go to Google backups; release builds have minify disabled.
- UI theme: dark, lime accent `#B7F34A`, fonts Oswald (headings) and Manrope (body).
