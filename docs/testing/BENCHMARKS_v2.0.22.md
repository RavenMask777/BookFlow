# BookFlow v2.0.22 — Device Transition Benchmarks

- **Device**: Xiaomi M2103K19I (Android 13 / API 33)
- **WebView**: `com.google.android.webview 159.0.8154.58`
- **Refresh Rate**: `60 Hz` (`16.67 ms` frame budget)
- **App Version**: `2.0.22 (20022)`
- **Book**: *Lord of the Mysteries* (`fontId: epub-default`, `fontSizePx: 16`, `animationSpeedMs: 320`)
- **Blocked Remote Requests**: `0` across all runs

## Raw Results (v2.0.22)

| Pagination Mode | Transition | Frames | P50 (ms) | P90 (ms) | P99 (ms) | Max (ms) | Jank >16ms | Jank Active | Turn P50 (ms) | Turn P90 (ms) | Turn P99 (ms) |
| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `PROTO_A_NATIVE_SCROLL` | `CURL` | 233 | 21.62 | 69.29 | 135.36 | 138.20 | 228 | 228 | **363.06** | **382.06** | 421.82 |
| `PROTO_A_JS_SCROLL` | `CURL` | 244 | 22.42 | 60.83 | **132.97** | 149.86 | 232 | 229 | 376.06 | 422.62 | 423.52 |
| `PROTO_B_CONTROLLED_LAYOUT` *(retired in v2.0.23)* | `CURL` | 257 | 23.03 | 40.74 | 197.54 | 212.96 | 251 | 251 | 396.11 | 439.31 | 460.79 |
| `PROTO_A_NATIVE_SCROLL` | `COVER` | 244 | 23.07 | 84.16 | 134.81 | 148.98 | 230 | 230 | 371.38 | 383.65 | **386.40** |
| `PROTO_A_JS_SCROLL` | `COVER` | 248 | 23.32 | 85.91 | **132.79** | **134.38** | 246 | 246 | **369.28** | **383.35** | 412.41 |
| `PROTO_B_CONTROLLED_LAYOUT` *(retired in v2.0.23)* | `COVER` | 228 | 21.41 | 76.77 | 227.95 | 239.76 | 221 | 220 | 398.62 | 477.11 | 480.34 |
| `VERTICAL_SCROLL` | `VERTICAL_SCROLL` | 38 | **16.55** | **19.37** | **26.00** | **26.00** | 18 | 16 | **0.47** | **0.59** | **0.73** |

## v2.0.21 → v2.0.22 Delta (Draw-Loop Fix)

Removing `LAYER_TYPE_HARDWARE` from `TransitionOverlayView`, reusing `LinearGradient` shaders via `Matrix`, and lazily allocating the second snapshot slot produced clear tail-latency and turn-duration gains on the winning paged engines:

- **`PROTO_A_NATIVE_SCROLL` + `CURL`**: P50 `22.36 → 21.62 ms`, P99 `137.87 → 135.36 ms`, Max `147.47 → 138.20 ms`, Turn P50 `379.47 → 363.06 ms`, Turn P90 `420.50 → 382.06 ms` (`-38.4 ms`).
- **`PROTO_A_NATIVE_SCROLL` + `COVER`**: P90 `90.97 → 84.16 ms`, P99 `167.40 → 134.81 ms` (`-32.6 ms`), Max `178.25 → 148.98 ms` (`-29.3 ms`), Turn P90 `422.25 → 383.65 ms`, Turn P99 `428.59 → 386.40 ms` (`-42.2 ms`).
- **`PROTO_A_JS_SCROLL` + `COVER`**: P99 `135.96 → 132.79 ms`, Max `139.07 → 134.38 ms`, Turn P50 `371.81 → 369.28 ms`, Turn P99 `421.48 → 412.41 ms`.
- **`PROTO_B_CONTROLLED_LAYOUT`**: Tail latency **worsened** (`CURL` P99 `159.12 → 197.54 ms`, Max `203.34 → 212.96 ms`; `COVER` P99 `220.57 → 227.95 ms`, Turn P99 `467.37 → 480.34 ms`) because mutating `pageFrame.style.height` and `transform` during turns drives Chromium reflow/raster cost independent of the overlay draw loop.

## Decision

- **`PROTO_B_CONTROLLED_LAYOUT` is retired in `v2.0.23`**, with silent migration to `PROTO_A_NATIVE_SCROLL` on load.
- Remaining modes: `PROTO_A_NATIVE_SCROLL` (primary paged), `PROTO_A_JS_SCROLL` (close secondary paged), and `VERTICAL_SCROLL` (continuous scroll, `16.55 ms` P50).
- Note: Animated turn durations still sit at `363–386 ms` against a `320 ms` target — the next high-value animation improvement is switching the transition loop to be clock-driven by elapsed time rather than frames drawn.
