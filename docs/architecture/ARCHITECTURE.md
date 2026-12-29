# BookFlow Architecture

BookFlow is an offline Android EPUB reader built from modular Gradle libraries, a sandboxed local WebView runtime, and non-destructive editing pipelines.

## Module Topology

```mermaid
flowchart TD
    APP[":app (Compose UI, Data, Shelf, Settings, Modals, Export)"]
    CTRL[":reader:controller (InputPriorityEngine, PageCurlMath, PageTransitionCoordinator, VerticalPullPhysics)"]
    WV[":reader:webview (ReaderWebViewOwner, Virtual Origin, Bridge)"]
    STYLE[":reader:style (BundledFontCatalog, WOFF2 Assets)"]
    BOOK[":core:book (jsoup 1.24.1 Parser, BookPipeline, Search, Replace)"]
    EPUB[":core:epub (Streaming ZIP, Validator, XHTML Sanitizer, Editing, Exporter)"]
    MODEL[":core:model (BookManifest, DurableAnchor, BookProfile, Settings)"]
    COMMON[":core:common (AppDispatchers, PerfRecorder, NaturalOrderComparator, Diagnostics)"]
    MIG[":migration (Legacy v1.6 Migration)"]
    JS["runtime-js (TypeScript -> reader_runtime.js <= 64 KiB + lazy chunks)"]

    APP --> CTRL
    APP --> WV
    APP --> STYLE
    APP --> BOOK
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
    BOOK --> MODEL
    EPUB --> MODEL
    EPUB --> COMMON
    JS -. "postMessage / CSP nonce" .-> WV
```

## Key Design Decisions

1. **Zero-Network Sandbox**
   - Manifests omit `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, and `WAKE_LOCK`.
   - EPUB assets and runtime scripts are served from the local virtual origin (`https://bookflow.invalid`) via `shouldInterceptRequest`.
   - Each chapter gets a per-load CSP header (`default-src 'none'`, nonce-gated `script-src`, `object-src 'none'`, `form-action 'none'`, no `unsafe-eval`).
   - Verified in CI by `scripts/check-android-security.mjs` and `aapt2 dump badging`.

2. **Single Transition Loop & Paged Layout**
   - `PageTransitionCoordinator` runs a single `Choreographer.FrameCallback` loop drawing outgoing snapshots in one hardware-accelerated pass directly to the window surface. Idle memory retains at most one warm snapshot bitmap slot via `trimIdleSnapshotPool()`.
   - `VERTICAL_SCROLL` is the continuous reading path; CSS multi-column pagination with leaf-block anchor preservation is the single paged engine. Keeping one paged engine avoids divergent anchor/selection behavior and keeps core `reader_runtime.js` within its **65,536-byte (64 KiB)** CI ceiling (`62,544 / 65,536` bytes), with optional CSP-nonce lazy chunks `reader_images.js` (`6,249 / 49,152` bytes) and `reader_extras.js` (`17,571 / 49,152` bytes).

3. **Non-Destructive Editing & Per-Book Profiles**
   - Glossary rules and paragraph rewrites never mutate the original EPUB on disk. Changes are applied at render time and exported only to a user-chosen SAF copy after a preview dialog.
   - `BookProfile` (`:core:model`) and `BookProfileStore` (`:app`) persist optional per-book overrides keyed by normalized `fileSha256`, falling back to global preferences for unset fields.

4. **File Organization**
   - Theme, calendar, and about/library dialogs are split across `AppThemeAndInfoModals.kt`, `ReadingCalendarModal.kt`, and `LibraryAndInfoModals.kt`.
   - Pure calendar, color/HSV, font-binary, and bubble helpers live in `AppStateHelpers.kt` alongside `AppStateModels.kt`.
   - Splitting `ReaderSessionController.kt` is deferred until incremental local Gradle verification is available.

5. **Platform & Feature Choices**
   - **In-Process Offline TTS:** `OfflineTtsController` uses local-only Android `TextToSpeech` voices, `AudioFocusRequest`, and a runtime `ACTION_AUDIO_BECOMING_NOISY` receiver. Foreground media services and notifications are omitted to avoid adding `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, or `WAKE_LOCK`.
   - **Offline Format Conversion:** `PlainTextAndFb2ToEpubConverter` (`:core:epub`) converts `.txt`/`.fb2` imports into EPUB 3.3 archives in private app storage before passing them to the streaming parser.
   - **Spine Chunking:** Planned via `SpineChunkPlanner` (`:core:epub`); see `docs/architecture/SPINE_CHUNKING.md`.
   - **Platform Target:** `targetSdk = 36`, `minSdk = 26`, with predictive back enabled (`android:enableOnBackInvokedCallback="true"`).

6. **Unified Text Pipeline (`:core:book`)**
   - Uses offline `org.jsoup:jsoup:1.24.1` (MIT) with UTF-16 source-span tracking (`SourceSpan`), tolerant HTML5 recovery, strict XML mode, and deterministic SHA-256 `blockId`s aligned to body-relative paths.
   - Sequence: `Original -> Source override -> Paragraph edits (two-pass single-consume matching) -> Term rules (<pre> protected) -> EditedBookDocument`.
   - Shared consumers: **Offline Read Aloud (TTS)**, **In-Book Search & Dictionary Lookup**, **Book Tools Consistency & Exact-Path Bulk Replace**, and **Share Chapter as TXT**.
   - Raw XHTML modification (Share as HTML and modified EPUB export) preserves original markup, CSS, and entities inside `EpubTermExportEngine`.
