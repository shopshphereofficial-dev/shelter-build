# Pocket AI Studio

An original Android app foundation for a private, offline-first AI workspace.

## Current milestone (0.1.0)
- Native Kotlin + Jetpack Compose interface.
- Dark visual system with Chat, Models and Settings areas.
- Android min SDK 26; target/compile SDK 36.
- No network permission, analytics SDK, account system, or bundled model weights.
- GitHub Actions builds a debug APK artifact.

## Important status
This first build is the **UI foundation**, not a functioning AI assistant yet. Local text inference, model downloads/checksum verification, and image generation are not connected in this milestone. The chat send control is intentionally disabled rather than pretending to generate answers.

## Model and licence policy
No model weights are bundled. Each candidate model must be reviewed separately for its model licence, upstream component licences, redistribution terms, acceptable-use restrictions, and provenance before being offered in-app. Runtime licence and notices will be shipped with the relevant implementation.

## Build
Open this directory in Android Studio (JDK 17+, Android SDK 36) or run:
```bash
gradle assembleDebug
```
The CI workflow runs on pushes to the `pocket-ai-studio` branch when this directory changes.

## Identity
Package: `com.utilitynest.pocketai`
