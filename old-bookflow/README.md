# BookFlow v1.x Archive (`old-bookflow`)

This directory archives the legacy **BookFlow v1.0.0 – v1.6.0** codebase (React 19 + TypeScript + Vite PWA + Capacitor Android wrapper).

As of **BookFlow v2.0.0**, BookFlow was rewritten as a 100% native **Kotlin + Jetpack Compose** Android application located in [`../android`](../android) and promoted to the primary `app.bookflow.reader` public release channel.

## Archived Contents
- `src/` — Legacy React/TypeScript EPUB reader, IndexedDB storage (`bookflow_offline_db`), paged/vertical views, and utility unit tests
- `native-android/` — Legacy Capacitor `MainActivity` Java overrides & Gradle signing scripts
- `scripts/configure-android-project.ts` — Capacitor Android project patching script
- `capacitor.config.json` — Legacy Capacitor `app.bookflow.reader` wrapper configuration (`https://localhost` origin)
- `QA/` & `docs/qa/` — Historical v1.4.x–v1.6.0 QA reports and test suites
- `package.json`, `vite.config.ts`, `index.html` — Snapshot of the v1.6.0 web/Capacitor build configuration

## Migrating Data from v1.6.0 to v2.0.0
Installing **BookFlow v2.0.0** (`BookFlow-v2.0.0-universal.apk`) directly over BookFlow v1.6.0 preserves `app.bookflow.reader` and the permanent release signing certificate. On first launch, v2.0.0 runs a read-only IndexedDB streamer (`android/migration`) against the legacy `https://localhost` (`bookflow_offline_db`) database to migrate your imported EPUBs, reading progress, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences automatically without modifying or deleting legacy data.
