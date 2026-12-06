# BookFlow v1.4.1 — EPUB Rendering Fixes, Resume Reading & Opt-In TTS

**BookFlow v1.4.1** (`versionCode 10401`, package `app.bookflow.reader`) is a stability and usability release focused on fixing EPUB blank-screen rendering bugs, reopening your last read book automatically at its saved position, and making Text-to-Speech strictly opt-in without unwanted notifications.

> **Updating from v1.4.0:** Install `BookFlow-v1.4.1.apk` directly over your existing BookFlow installation—do **not** uninstall first. It uses the exact same `app.bookflow.reader` package ID and permanent release signing certificate, so your offline library, reading progress, bookmarks, annotations, themes, and saved TTS preferences remain intact.

---

## What's Fixed & Improved in v1.4.1

### Reader & EPUB Compatibility Fixes
- **Fixed Blank-Screen EPUB Rendering**:
  - Corrected XHTML sanitization order so self-closing `<script .../>` and `<style .../>` tags no longer swallow chapter body HTML.
  - Added support for XML namespace prefixes (`<opf:...>`, `<xhtml:...>`, `<c:...>`) and Windows backslash (`\`) archive paths inside container, OPF, TOC, and chapter files.
  - Filtered off-screen and invisible CSS layout traps (`position: fixed|absolute` offsets, negative/huge `text-indent`, `opacity: 0`, `font-size: 0`, `visibility: hidden`, clip traps) while preserving normal book styling.
  - Adapted inline text colors (`color: #000` / near-white) against dark and light reader themes so text stays legible.
- **Open Directly to Your Last Book & Saved Position**:
  - Launching BookFlow now opens straight into your most recently read EPUB at its saved chapter and vertical scroll offset or paged page index instead of stopping on the bookshelf first (while still supporting **Back to library** and explicit launch intents).

### Text-to-Speech (TTS) Opt-In & Notification Fixes
- **Strictly Opt-In TTS**: TTS, playback notifications, lock-screen media controls, and background playback now all default to **OFF** on fresh installs and `v1.4.0 -> v1.4.1` upgrades, while preserving your existing voice, language, speed, pitch, and per-book overrides.
- **Zero Automatic Engine or Notification Startup**: Opening BookFlow, importing an EPUB, switching chapters, or reading silently no longer initializes `TextToSpeech`, publishes playback notifications, or activates a `MediaSession`.
- **Clean On-Demand Controls & Cleanup**:
  - Tapping **Speak (TTS)** while turned off opens a confirmation prompt instead of starting playback silently.
  - Background foreground services, notifications, and lock-screen controls activate only during explicit active playback when enabled in **Options → TTS**, and automatically tear down on Stop, Disable, chapter completion, or a 5-minute pause timeout.
  - Home-screen **BookFlow Read Aloud** widget remains passive when TTS is turned off or idle.
