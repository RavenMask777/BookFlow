# BookFlow v1.5.0 — Performance Optimization, Instant Startup & Stability Release

**BookFlow v1.5.0** (`versionCode 10500`, package `app.bookflow.reader`) is a performance, memory efficiency, and stability release delivering faster startup, smoother chapter navigation, tighter reading-position persistence, and zero-drop rapid page turns.

> **Updating from v1.4.0 / v1.4.1:** Install `BookFlow-v1.5.0.apk` directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID and permanent release signing certificate, so your offline library, reading progress, bookmarks, annotations, themes, and saved TTS preferences remain intact.

---

## What's Improved & Fixed in v1.5.0

### Performance, Startup & Memory Optimization
- **Code-Split Startup & On-Demand Reader Modules**: Lazy-loaded the reader canvas, EPUB archive parser, and secondary drawers/modals (`Options`, `Contents`, `Glossary`, `Gallery`, `Book Info`, `Quote Share`) with vendor chunking, cutting initial entry JavaScript by over **80%** (`1,076 kB` → `~198 kB`).
- **Faster EPUB Import & CSS Sanitization**: Indexed archive lookups (`O(1)` ZIP map), bounded CSS inline-image caching across chapters, and LRU-cached runtime CSS sanitization.
- **Typed-Array Annotation Highlighting & Debounced Search**: Eliminated per-character heap object allocations when applying highlights/notes to long chapters, debounced chapter search (`120 ms`), and coalesced scroll and edge-gesture updates with `requestAnimationFrame`.
- **Keyed Local Storage Lookups**: Switched single-book reads (TTS progress, per-book preferences, reader settings, and last-read timestamps) to direct IndexedDB primary-key lookups with hardened JSON fallback recovery.

### Reading Position, Android Stability & Navigation Reliability
- **Fixed Android `addListener(...).then` Book-Open Crash**: Wrapped native Capacitor `BookFlowTts.addListener` and listener cleanup handles safely so opening any EPUB inside the Android APK never fails with `t.addListener(...).then is not a function`.
- **Reliable Progress Flush & Mode Sync**: Flushes live reading position immediately on exit (`Back to library`, `pagehide`, and backgrounding) and keeps vertical scroll ratio synchronized when switching between Paged and Vertical Scroll modes.
- **Zero-Drop Rapid Page Turns**: Rapid consecutive `ArrowRight`/`ArrowLeft` presses and quick taps now commit in-flight turn animations cleanly without dropping intermediate pages.
