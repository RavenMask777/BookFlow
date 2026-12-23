# BookFlow Architecture

BookFlow is a strict zero-network, privacy-first Android EPUB reader built around modular Gradle libraries, a sandboxed local WebView runtime, and non-destructive editing pipelines.

## Module Topology

```mermaid
flowchart TD
    APP[":app (Compose UI, Shelf, Settings, Modals, Export)"]
    CTRL[":reader:controller (InputPriorityEngine, PageTransitionCoordinator, VerticalPullPhysics)"]
    WV[":reader:webview (ReaderWebViewOwner, Virtual Origin, Bridge)"]
    STYLE[":reader:style (BundledFontCatalog, WOFF2 Assets)"]
    EPUB[":core:epub (Streaming ZIP, XHTML Sanitizer, Editing Moat, Exporter)"]
    MODEL[":core:model (BookManifest, DurableAnchor, BookProfile, Settings)"]
    COMMON[":core:common (AppDispatchers, PerfRecorder, DiagnosticBreadcrumbs)"]
    MIG[":migration (Legacy v1.6 Migration Spike)"]
    JS["runtime-js (TypeScript -> reader_runtime.js <= 72 KiB)"]

    APP --> CTRL
    APP --> WV
    APP --> STYLE
    APP --> EPUB
    APP --> MODEL
    APP --> COMMON
    APP --> MIG
    WV --> EPUB
    WV --> STYLE
    WV --> MODEL
    WV --> COMMON
    CTRL --> MODEL
    STYLE --> MODEL
    EPUB --> MODEL
    EPUB --> COMMON
    JS -. "postMessage / CSP nonce" .-> WV
```

## Key Design Decisions

1. **Zero-Network Sandbox**
   - No `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, or `WAKE_LOCK` permissions.
   - All EPUB assets and runtime scripts are served from the local virtual origin (`https://bookflow.invalid`) via `shouldInterceptRequest`.
   - Every chapter receives a strict per-load CSP header (`default-src 'none'`, nonce-gated `script-src`, `object-src 'none'`, `form-action 'none'`, zero `unsafe-eval`).
   - Enforced on every push by `scripts/check-android-security.mjs` and `aapt2 dump badging`.

2. **Single Authoritative Transition Loop (Paged Engine Decision)**
   - `PageTransitionCoordinator` uses a single Choreographer frame-clock loop (`Choreographer.FrameCallback`) drawing outgoing snapshots in a single hardware-accelerated pass directly to the window surface (avoiding dual-layer FBO copies).
   - Native vertical scrolling (`VERTICAL_SCROLL`) remains the primary continuous reading path; CSS multi-column pagination with leaf-block anchor preservation remains the single paged layout engine. Introducing a second paged rendering engine is explicitly rejected to keep `reader_runtime.js` under its **72 KiB (73,728 bytes)** budget and avoid divergent anchor/selection behavior.

3. **Non-Destructive Editing & Per-Book Profiles**
   - Glossary rules and paragraph rewrites never mutate the original EPUB on disk. Changes are applied dynamically at render time and exported only to a user-chosen SAF copy after a read-only `ExportChangeReportDialog` preview.
   - `BookProfile` (`core:model`) and `BookProfileStore` (`reader:data`) persist optional per-book overrides keyed by normalized `fileSha256`, falling back cleanly to global preferences for any unset field.

4. **Phase 5 Modular Splits**
   - `AppThemeAndInfoModals.kt` split into `AppThemeAndInfoModals.kt` (theme + book info, ~734 lines), `ReadingCalendarModal.kt` (~615 lines), and `LibraryAndInfoModals.kt` (~549 lines).
   - `AppStateModels.kt` split to extract pure calendar, color/HSV, font-binary, and bubble utilities into `AppStateHelpers.kt` (~574 lines).
   - `ReaderSessionController.kt` splitting is deferred until a local Gradle/JDK environment is available for incremental refactor verification.

5. **Phase 6 Platform & Feature Decisions**
   - **In-Process Offline TTS:** `OfflineTtsController` runs strictly in-process using local-only Android `TextToSpeech` voices, `AudioFocusRequest`, and a runtime `ACTION_AUDIO_BECOMING_NOISY` receiver. A foreground media service and lockscreen notification are intentionally omitted to keep `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, and `WAKE_LOCK` out of every manifest.
   - **Offline Format Conversion:** `PlainTextAndFb2ToEpubConverter` (`core:epub`) converts `.txt`/`.fb2` imports into valid EPUB 3.3 archives inside the private books directory before opening them through the standard streaming parser.
   - **Spine Chunking (Z-4):** Planned via `SpineChunkPlanner` (`core:epub`) and documented in `docs/architecture/SPINE_CHUNKING.md` without changing live reader indexing yet.
   - **Platform Target:** Targets Android API 36 (`targetSdk = 36`) with `android:enableOnBackInvokedCallback="true"` for predictive back gestures.
