# Kotlin ↔ WebView JS Bridge Contract

Source of truth: [`schemas/bridge-contract.schema.json`](../../schemas/bridge-contract.schema.json)
Automated CI enforcement: `node scripts/check-bridge-contract.mjs` (`npm run check:bridge`)

Every message exchanged between `ReaderWebViewOwner.kt` and `readerRuntime.ts` uses a JSON envelope scoped to the active document load's `sessionId`:

```json
{
  "sessionId": "s-<uuid>",
  "type": "<event-or-command>",
  "payload": {}
}
```

Stale messages whose `sessionId` does not match the active session are silently dropped on both sides.

## JS → Kotlin Events (`sendToKotlin`)

| Event `type` | Purpose | Key Payload Fields |
| :--- | :--- | :--- |
| `ready` | Runtime initialized and listening for commands | `schema` |
| `layout` | Measured pagination breaks and viewport dimensions | `mode`, `layoutVersion`, `pageCount`, `currentPage`, `viewportWidth`, `viewportHeight`, `pageBreaksY`, `measureMs`, `layoutCacheHit` |
| `location` | Durable anchor and optional page hint | `anchor`, `pageHint` |
| `selection` | Text selection state and paragraph context | `active`, `text`, `rect`, `paragraph` |
| `annotationTapped` | User tapped a saved highlight | `id` |
| `footnoteTapped` | User tapped an inline noteref marker | `href`, `label`, `bodyText`, `rect` |
| `epubCss` | Dominant publisher CSS typography snapshot | `hasProse`, `fontSizePx`, `fontWeight`, `fontItalic`, `fontUnderline`, `textShadow`, `lineHeight`, `paragraphSpacingEm`, `letterSpacingEm`, `textAlign`, `hyphenation`, `zoomScale` |
| `imageLongPressed` | Long-press on an illustration or photo | `src`, `alt`, `caption` |
| `editProvenance` | Long-press on glossary term or edited paragraph | `kind`, `id`, `original`, `current` |
| `fontsSettled` | Web font faces settled after layout remeasure | `epoch` |
| `ttsAnchorRect` | Normalized vertical viewport bounds (0..1) of spoken TTS line/word for Reading Ruler tracking | `top`, `bottom` |
| `error` | Runtime bridge parse/execution error | `code` |

## Kotlin → JS Commands (`sendCommand`)

| Command `type` | Purpose | Key Payload Fields |
| :--- | :--- | :--- |
| `applyStyle` | Applies typography, colors, margins, condense, glossary rules, paragraph edits, font roles | `fontSizePx`, `fontFamily`, `condensePercent`, `targetPage`, `scrollToEnd` |
| `measure` | Triggers a layout measurement pass | `targetPage` |
| `goToPage` | Jumps to a 0-based page index | `index` |
| `goToEnd` | Jumps to final page / bottom scroll offset | *(none)* |
| `goToAnchor` | Navigates to a `DurableAnchor` or fragment | `elementPath`, `elementId`, `fragment`, `chapterProgress`, `align` |
| `clearSelection` | Clears active DOM selection ranges | *(none)* |
| `chapterEnter` | Plays directional chapter entrance animation | `forward`, `durationMs` |
| `ttsHighlight` | Highlights currently spoken paragraph/word range, follows scroll/page, and reports anchor bounds | `active`, `elementId`, `elementPath`, `text`, `wordStart`, `wordEnd`, `followScroll` |
