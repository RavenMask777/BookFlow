# Security Summary

**Reviewed Files**: 22
**Issues Resolved**: 6

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Untrusted EPUB HTML & SVG | `src/utils/epubParser.ts` | 198 | Chapter sanitization stripped `<script>`, `<style>`, `<link>`, and whitespace-prefixed `on*=` attributes, leaving `<iframe>`/`<object>`/`<form>` tags, slash-separated handlers (`<img/onload=...>`), `javascript:`/`vbscript:` URIs, unescaped `data-epub-path`, and uncleaned SVG scripts unhandled. | High | Fixed | Stripped all executable/embedded block tags (`iframe`, `object`, `embed`, `applet`, `form`, `meta`, `base`), cleaned slash/whitespace event handlers and unsafe URI schemes across tag attributes, escaped `data-epub-path`, wrapped `decodeURIComponent` safely, and sanitized SVG buffers before encoding. |
| Glossary HTML & Regex Injection | `src/utils/textEngine.ts` | 15 | Glossary replacement rules inserted raw replacement strings into HTML segments rendered in the reader, and string-based `.replace()` expanded `$` tokens. | High | Fixed | Escaped HTML special characters (`&`, `<`, `>`, `"`, `'`) in glossary replacement text before inserting into HTML segments and switched to callback replacers so `$` sequences remain literal. |
| Annotation CSS Injection | `src/utils/textEngine.ts` | 43 | Highlight color strings were interpolated directly into inline `style="..."` attributes without format validation. | Medium | Fixed | Enforced strict `#RGB`..`#RRGGBBAA` hex validation via `sanitizeHexColor()` with `#38BDF8` fallback. |
| Backup JSON Import Validation | `src/utils/storageDb.ts` | 289 | Imported backup JSON payloads were written directly to storage after only checking `version === 1`. | Medium | Fixed | Added runtime plain-object/array type checks, stripped `__proto__`/`constructor`/`prototype` keys, sanitized imported annotation colors, and validated custom font and `customThemes` background image data URL prefixes. |
| Custom Font & Background URL Guards | `src/components/ReaderView.tsx` | 327 | Custom font `<style>` generation and CSS `backgroundImage: url(...)` accepted arbitrary strings if restored from modified storage. | Medium | Fixed | Restricted custom font IDs to `[a-zA-Z0-9_-]+` with `data:font/` or `data:application/` prefixes, guarded all `url(...)` styles with `isSafeImageUrl()`, and enforced image MIME type and 8 MB upload limits in `BackgroundGalleryModal` and `BookInfoModal`. |
| Stats Timezone & Asset Bloat | `src/components/ReaderView.tsx`, `vite.config.ts` | 223 | Daily reading seconds were recorded using UTC date keys while the calendar read local date keys, and production builds copied 251 MB of workspace attachment recordings into `dist/`. | Low | Fixed | Unified daily stats on `formatLocalDateKey(Date.now())`, excluded `assets/aistudio/**` from Workbox precache and production `dist/`, and wired `VITE_BASE_PATH` for GitHub Pages. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Local-Only Persistence | `src/utils/storageDb.ts` | All books, annotations, bookmarks, glossaries, and settings are stored locally in IndexedDB with `localStorage` fallback and no external server transmission. |
| External Lookup Links | `src/components/SelectionContextMenu.tsx` | Dictionary, translation, and AI app links URL-encode selected text with `encodeURIComponent` and open with `noopener,noreferrer`. |
| Dependency Audit | `bun.lock` | `bun audit` found zero advisories in runtime dependencies (`jszip`, `react`, `lucide-react`, `motion`) and two moderate build-time advisories inside `vite-plugin-pwa > workbox-build > glob/minimatch`, which do not execute in the shipped browser or APK runtime. |

## PoC Verification

### Untrusted EPUB Chapter & Glossary Payload Sanitization

#### Summary
| Field | Value |
|---|---|
| Issue Type | Unsanitized HTML / Event Handler / CSS Injection |
| Impact | High |
| Affected File | `src/utils/epubParser.ts:198`, `src/utils/textEngine.ts:32` |
| Test Scenario | Imported EPUB chapter containing `<script>alert(1)</script>`, `<iframe src="https://evil.example">`, `<a href="javascript:alert(1)">`, `<img/onload=alert(1) src="../images/plate.jpg">`, plus glossary rule replacing `"Hero"` with `<img src=x onerror=alert(1)> $&` and annotation color `"red; background:url(javascript:alert(1))"`. |

#### How It Was Fixed
`sanitizeChapterHtml()` strips dangerous block/void elements (`script`, `iframe`, `object`, `embed`, `form`, `meta`, `base`), removes both whitespace- and slash-separated `on*` event attributes, neutralizes `javascript:` / `vbscript:` / non-image `data:` URIs to `#`, and escapes attribute values. `applyGlossaryToHtml()` HTML-escapes replacement strings before injecting them into prose, and `buildAnnotationStyleAttr()` validates colors strictly against `#RGB`..`#RRGGBBAA`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Crafted chapter HTML enters `sanitizeChapterHtml()` in `src/utils/epubParser.ts:198` | Payload enters sanitizer |
| 2 | Tag stripper removes `<script>` and `<iframe>`; attribute cleaner strips `/onload=alert(1)` and rewrites `href="javascript:..."` to `href="#"` at `src/utils/epubParser.ts:207-220` | Executable HTML/JS neutralized |
| 3 | Crafted glossary rule and annotation color enter `applyGlossaryToHtml()` and `injectAnnotationsIntoHtml()` in `src/utils/textEngine.ts:32-115` | Glossary output escaped to `&lt;img ...&gt;`; invalid color replaced by `#38BDF8` |
| 4 | Verified by unit tests in `src/utils/epubParser.test.ts` and `src/utils/textEngine.test.ts` | **Handled Safely** |

#### Conclusion
**Fix Verified** — Malicious markup, slash-separated event handlers, unsafe URI schemes, and injected CSS/HTML payloads from imported EPUBs, glossary rules, or backup files cannot execute when rendered in BookFlow.
