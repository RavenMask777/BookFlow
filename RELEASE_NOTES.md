# BookFlow v1.4.0 — Read Aloud (TTS) & Reader Redesigns

This release introduces full **Read Aloud (Text-to-Speech)** support across Web and Android APK, a **redesigned zero-delay Selection Context Menu**, an upgraded **27-font Reading Typography Studio**, and smoother reader UI controls.

---

## Highlights in v1.4.0

### Read Aloud (Text-to-Speech / TTS)
- **Floating TTS Playback Panel**: Play, pause, stop, jump by paragraph or chapter, cycle playback speed (`0.85x–2.0x`), track segment progress, and resume from your saved listening position.
- **Dedicated TTS Settings Tab**: Choose speech engine and voice, set narration language (`Auto` from EPUB metadata or manual locale), fine-tune rate (`0.50x–2.50x`) and pitch (`0.50–2.00`), toggle follow-along sentence highlighting and auto-scroll page tracking, configure a Sleep Timer (`15m–60m` or `End of Chapter`), and save per-book voice/speed overrides.
- **Android Native TTS Service & Widget**: Background foreground-service playback with media notification controls, automatic pause/resume behavior around phone calls and audio focus interruptions, and a home-screen **BookFlow Read Aloud** widget.
- **Collision-Safe Voice Handling**: Deduplicates identical system voices and disambiguates colliding voice URIs cleanly without React duplicate-key errors.

### Context Menu & Highlight Redesign
- **Zero-Delay Selection Context Menu**: Snappy, instant-opening floating toolbar smartly anchored above selected text with a directional pointer caret and `visualViewport` edge clamping.
- **1-Tap Highlight & Style Strip**: Apply or recolor highlights instantly with color swatches and 4 visual styles (`Solid Fill`, `Underline`, `Strikethrough`, `Squiggly Underline`), plus 1-tap **Unhighlight** on existing annotations.
- **Frequency-Ordered Layout**: Quick-access 5-action bar (`Highlight`, `Note`, `Define`, `Copy`, `More`) paired with an organized drawer for *Reading & Tools* (`Read Aloud`, `Quote Card`, `Replace Term`, `Share Text`), *Reference & Language* (`Translate`, `Web Search`, `Wikipedia`), and *Ask AI* (`Gemini`, `ChatGPT`, `Claude`, `Grok`), customizable directly in the menu.
- **Reliable Highlighting & Handles**: Draggable selection range handles with a circular magnifying loupe and consistent annotation rendering across both Paged and Vertical Scroll modes.

### Typography Studio & UI Usability Redesigns
- **27 Curated Reading Fonts**: Expanded Sans-serif (`12`), Serif (`10`), and Rounded (`5`) font library with category filtering, true-typeface preview cards, consistent sample reading text, and comfortable `400/500` body weights.
- **Smart Default Font Handling**: Automatically uses **Helvetica** when an EPUB has no embedded font files (distinguishing CSS `font-family` declarations from actual embedded font binaries) while preserving original typography when embedded fonts are present.
- **Cleaner Visual Options Cards**: Separated **Margins** (`26px` left/right, `36px` top/bottom defaults) and **Spacing** cards, added a dedicated **Font Weight & Scale** card alongside restored **Bold** and formatting toggles, and removed menu open/close delays while keeping page-turn animations untouched.
- **Immersive System Bars Sync**: Syncs Android status and navigation bars cleanly with reader chrome and option sheets.
