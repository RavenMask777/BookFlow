# BookFlow v1.6.0 — Reader-Only Stabilization, Memory Optimization & Universal APK Release

**BookFlow v1.6.0** (`versionCode 10600`, package `app.bookflow.reader`) is a reader-only stabilization, memory optimization, and maintenance release shipping as a single universal Android APK (**`BookFlow-v1.6.0-universal.apk`**) for Android 8.0+ (`minSdk 26`, `targetSdk 37`).

> **Updating from v1.4.0 / v1.4.1 / v1.5.0:** Install **`BookFlow-v1.6.0-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`10600`), and permanent release signing certificate so your offline library, reading progress, bookmarks, annotations, glossaries, and themes remain intact.

---

## What's Improved & Fixed in v1.6.0

### Reader-Only Architecture & Universal Packaging
- **Complete TTS Removal in Official Build**: Removes all Text-to-Speech UI, playback services (`BookFlowTtsService`), home-screen widget (`BookFlowTtsWidgetProvider`), and media/notification permissions (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, `WAKE_LOCK`) that were still packaged in the published `v1.5.0` APK.
- **Single Universal APK (`BookFlow-v1.6.0-universal.apk`)**: Packaged without ABI splits and containing pure DEX/WebView assets (no ABI-specific `.so` native libraries), supporting Android `8.0+` (`minSdk 26`, `targetSdk 37`).

### Memory, Pagination & Processing Efficiency
- **Leaner Paged DOM Measurement**: Removed the duplicate hidden chapter DOM copy (`measureProseRef`) in horizontal paged mode and gated adjacent previous-chapter measurement strictly to page `0`, cutting large-EPUB headless Chromium JS heap usage from **18.88 MB** down to **10.16 MB (-46.2%)** while keeping chapter page counts and backward chapter turns consistent.
- **Pre-Compiled Glossary Rules & Faster Chapter Search**: Compiled active glossary `RegExp` matchers once per search/HTML pass (`compileGlossaryRules`), improving 220-chapter Node search latency by **63.0%** without glossary and **32.0%** with 10 active glossary rules.
- **Bounded LRU Processed Image Cache & Gesture Coalescing**: Added an entry count (`24`) and character budget (`12 MB`) cap with LRU recency refresh in `imageProcessor.ts`, gated `crossOrigin = 'anonymous'` strictly to HTTP/HTTPS sources, and unified vertical/paged edge-swipe brightness/font adjustments (`requestAnimationFrame`-coalesced).

### Reliability, Concurrency & Data Integrity
- **Clean Open-Book Deletion**: Prevented unmount progress/stats flushes from recreating IndexedDB entries after deleting an active book (`0` orphaned records verified across all object stores).
- **Concurrent Book Open Ordering & Import Rollback**: Added monotonic request sequence tracking for rapid book selection and rolled back partial failed brand-new EPUB imports cleanly.
- **EPUB Font Archive & Promise Guards**: Normalized Windows backslash archive paths during un-manifested font discovery and guarded async chapter image processing promises against unhandled rejections.

### Repository & Release Hygiene
- **Unused Dependencies Removed**: Removed unused packages (`@google/genai`, `dotenv`, `express`, `motion`, `@types/express`) from `package.json` and `bun.lock`.
- **Single Release Workflow Trigger**: Configured `.github/workflows/release-apk.yml` to build **`BookFlow-v1.6.0-universal.apk`** exclusively on `v*` tags (matching `package.json`) and manual `workflow_dispatch`, preventing duplicate workflow runs.
- **Updated Reader-Only Documentation**: Refreshed `README.md`, `CHANGELOG.md`, and `docs/qa/` so all active documentation accurately reflects the reader-only architecture (`React 19`, `TypeScript`, and `Capacitor Android` with Java `MainActivity` + Gradle).
