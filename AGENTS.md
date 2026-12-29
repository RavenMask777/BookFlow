# AGENTS.md

Guidelines for contributors and coding agents working in the BookFlow repository.

## Project boundaries

- **Android app:** Pure Kotlin + Jetpack Compose with a bundled TypeScript/JS WebView runtime (`android/reader/runtime-js/` -> `android/reader/webview/src/main/assets/runtime/reader_runtime.js`). No NDK, C/C++, or Rust.
- **Offline by default:** Do not add `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, or `WAKE_LOCK` permissions, cloud sync, analytics, or built-in LLM API calls.
- **No Material Icons dependency:** `android/app/build.gradle.kts` does not depend on `material-icons-core` or `material-icons-extended`. Reuse or add vector helpers in `android/app/src/main/kotlin/app/bookflow/reader/ui/IconsAndBrand.kt`.
- **JS bundle ceiling:** `reader_runtime.js` has a hard CI limit of `81,920` bytes (80 KiB). Keep new features Kotlin-side until the runtime split lands.
- **Stable vs pre-release:** Keep `package.json`, `android/app/build.gradle.kts`, `README.md`, `CHANGELOG.md`, `RELEASE_NOTES.md`, and `src/utils/releaseHelpers.ts` locked to the current public stable release. Document in-progress `v2.23.0-alpha` work in `docs/DEV_NEXT.md`.
- **Licenses:** Keep `GPL-3.0-or-later` (`v2.20.0+`), `Apache-2.0` (`<= v2.19.0`), and bundled `OFL-1.1` font attributions intact. Keep `org.json:json` in `testImplementation` only.

## Modules

Only reference Gradle modules listed in `android/settings.gradle.kts`:
`:app`, `:core:common`, `:core:model`, `:core:book`, `:core:epub`, `:reader:style`, `:reader:webview`, `:reader:controller`, `:migration`.

## Writing style (docs and UI copy)

- Write like an Android maintainer: short, direct, neutral sentences.
- Avoid hype words (*flagship*, *revolutionary*, *game-changing*, *seamlessly*, *strictly*, *ultimate*), stacked em-dashes, and decorative status emojis in technical docs.
- Do not hard-code volatile `.kt` file counts or line counts in architecture/stack docs. Link to paths or module names instead.
- UI strings should be concise sentence case with standard Material 3 text sizes (`12sp` minimum for body/meta labels, `14sp` for primary list/body rows).

## Checks before pushing

Run these locally whenever you touch code, docs, manifests, or release files:

```bash
node scripts/check-docs.mjs
node scripts/check-android-security.mjs
node scripts/check-bridge-contract.mjs
node scripts/check-version-sync.mjs --allow-ahead
```

When JDK / Gradle / Android SDK are unavailable locally, say plainly that Kotlin compilation, JUnit execution, and APK verification run in GitHub Actions (`.github/workflows/android-ci.yml`).
