# BookFlow 2.0 WebView Settings Reference

| Setting | Value | Rationale |
|---|---|---|
| `javaScriptEnabled` | `true` | Required solely for the bundled, CSP-nonce-verified `reader_runtime.js`. All publisher `<script>` tags and `on*` handlers are stripped and blocked by `Content-Security-Policy`. |
| `javaScriptCanOpenWindowsAutomatically` | `false` | Blocks popup creation by document markup. |
| `allowFileAccess` | `false` | Disables `file://` URL reads. Resources load exclusively via virtual origin `https://reader.bookflow.invalid/`. |
| `allowContentAccess` | `false` | Prevents `content://` URI access from within document content. |
| `allowFileAccessFromFileURLs` | `false` | Defense-in-depth against cross-file reads. |
| `allowUniversalAccessFromFileURLs` | `false` | Defense-in-depth against cross-origin reads from `file://`. |
| `domStorageEnabled` | `false` | Untrusted EPUBs have zero access to `localStorage`/`sessionStorage`. *(Enabled only inside the isolated `LegacyExporterSpikeRunner` under `https://localhost`.)* |
| `databaseEnabled` | `false` | Disabled inside the reader WebView; persistence belongs to Kotlin/Room. |
| `cacheMode` | `WebSettings.LOAD_NO_CACHE` | Resources stream locally from app-managed archive files without duplicating chapters in Chromium disk HTTP cache. |
| `mixedContentMode` | `WebSettings.MIXED_CONTENT_NEVER_ALLOW` | Rejects downgrade/non-HTTPS resource loads (`shouldInterceptRequest` already blocks non-virtual hosts). |
| `setSupportZoom` / `builtInZoomControls` | `false` | BookFlow controls typography sizing directly via CSS variables and right-edge swipe without pinch-zoom layout distortion. |
| `mediaPlaybackRequiresUserGesture` | `true` | Prevents unexpected auto-playing media inside EPUB3 chapters. |
| `textZoom` | `100` | Explicit font sizing avoids double-scaling surprises when user picks exact pixel sizes. |
