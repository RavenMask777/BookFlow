# BookFlow v1.5.0 — Performance Optimization, Reader-Only Focus & Stability Release

**BookFlow v1.5.0** (`versionCode 10500`, package `app.bookflow.reader`) is a performance, memory efficiency, and stability release delivering faster startup, smoother chapter navigation, tighter reading-position persistence, zero-drop rapid page turns, and a streamlined reader-only Android build.

> **Updating from v1.4.0 / v1.4.1:** Install `BookFlow-v1.5.0.apk` directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID and permanent release signing certificate, so your offline library, reading progress, bookmarks, annotations, glossaries, and themes remain intact.

---

## What's Improved & Changed in v1.5.0

### Reader-Only Focus & Android Stability
- **Pure Offline EPUB Reader**: Removed all Text-to-Speech UI, playback notifications, foreground background services, lock-screen media controls, and home-screen widgets so BookFlow stays lightweight, fast, and free of extra Android permissions or Capacitor plugin overhead.

### Performance, Startup & Memory Optimization
- **Code-Split Startup & On-Demand Reader Modules**: Lazy-loaded the reader canvas, EPUB archive parser, and secondary drawers/modals (`Options`, `Contents`, `Glossary`, `Gallery`, `Book Info`, `Quote Share`) with vendor chunking, reducing initial entry JS by over **80%** (`1,076 kB` → `<180 kB`).
- **Faster EPUB Import & CSS Sanitization**: Indexed archive lookups (`O(1)` ZIP map), bounded CSS inline-image caching across chapters, and LRU-cached runtime CSS sanitization.
- **Typed-Array Annotation Highlighting & Debounced Search**: Eliminated per-character heap object allocations when applying highlights/notes to long chapters, debounced chapter search (`120 ms`), and coalesced scroll and edge-gesture updates with `requestAnimationFrame`.
- **Keyed Local Storage Lookups**: Switched single-book reads (reader settings and last-read timestamps) to direct IndexedDB primary-key lookups with hardened JSON fallback recovery.

### Reading Position & Navigation Reliability
- **Reliable Progress Flush & Mode Sync**: Flushes live reading position immediately on exit (`Back to library`, `pagehide`, and backgrounding) and keeps vertical scroll ratio synchronized when switching between Paged and Vertical Scroll modes.
- **Zero-Drop Rapid Page Turns**: Rapid consecutive `ArrowRight`/`ArrowLeft` presses and quick taps now commit in-flight turn animations cleanly without dropping intermediate pages.
