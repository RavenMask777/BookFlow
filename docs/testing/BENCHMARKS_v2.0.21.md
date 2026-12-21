# Transition Benchmarks — v2.0.21

Recorded on-device using BookFlow's built-in 25-turn transition benchmark, one mode at a time.

## Method

- **Device:** Xiaomi M2103K19I, Android 13 (API 33)
- **WebView:** `com.google.android.webview` 159.0.8154.58
- **Display:** 60 Hz nominal (frame budget: **16.67 ms**)
- **App:** v2.0.21 (`versionCode 20021`), EPUB-default font at 16 px
- **Fixture:** *Lord of the Mysteries* (illustrated multi-chapter EPUB)
- **Run config:** 25 turns per run, 320 ms target animation duration

### On-Device Observations

- **Subjective fluidity ranking (user hands-on):**
  1. **Native Scroll (`PROTO_A_NATIVE_SCROLL`)** — smoothest overall
  2. **JS Scroll (`PROTO_A_JS_SCROLL`)** — second best
  3. **Controlled Layout (`PROTO_B_CONTROLLED_LAYOUT`)** — noticeably worst
- In **Controlled Layout**, pages visibly shrunk during animation and the HUD showed drops to **30 Hz** (33.33 ms budget) and **50 Hz** rather than holding 60 Hz.
- All three modes hit `blockedRemoteRequests: 0`.

## CURL (320 ms target)

| Mode | Frames | P50 (ms) | P90 (ms) | P99 (ms) | Max (ms) | Jank >16 ms | Turn P50 (ms) | Turn P90 (ms) | Turn P99 (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `PROTO_A_NATIVE_SCROLL` | 256 | 22.36 | **40.12** | 137.87 | 147.47 | 239 (93.4%) | 379.5 | 420.5 | **420.6** |
| `PROTO_A_JS_SCROLL` | 241 | **20.05** | 44.68 | **125.16** | **139.85** | **207 (85.9%)** | **365.8** | **412.9** | 423.0 |
| `PROTO_B_CONTROLLED_LAYOUT` | 230 | 23.04 | 59.97 | 159.12 | **203.34** | 228 (99.1%) | 384.2 | 446.0 | **487.5** |

## COVER (320 ms target)

| Mode | Frames | P50 (ms) | P90 (ms) | P99 (ms) | Max (ms) | Jank >16 ms | Turn P50 (ms) | Turn P90 (ms) | Turn P99 (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `PROTO_A_NATIVE_SCROLL` | 242 | 23.07 | 90.97 | 167.40 | 178.25 | 242 (100%) | 374.2 | 422.3 | 428.6 |
| `PROTO_A_JS_SCROLL` | 251 | 23.05 | **46.55** | **135.96** | **139.07** | 251 (100%) | **371.8** | **383.7** | **421.5** |
| `PROTO_B_CONTROLLED_LAYOUT` | 233 | 22.71 | 60.01 | 220.57 | **242.65** | 230 (98.7%) | 393.4 | 462.5 | **467.4** |

## Analysis & Next Actions

1. **Controlled Layout clearly loses** on both human fluidity and tail latency: `Max` jumped to **203–243 ms** (vs **139–178 ms** on both `PROTO_A` modes), `P99` hit **159–221 ms**, and `Turn P99` hit **467–488 ms**. Its `applyControlledPageSlice` height mutation competes with animation painting on the Helio G95 GPU, dropping the display to 30 Hz (reflected in the exact `60.0 ms` P90).
2. **Native Scroll vs JS Scroll:** Both `PROTO_A` engines are strongly ahead of `PROTO_B`. Native Scroll felt smoothest in-hand because `wv.scrollTo()` commits synchronously in Kotlin without a JS bridge round-trip competing with the opening frame. JS Scroll was close behind in feel and posted slightly lower `Max` / `COVER P90` numbers.
3. **Why every animated run clustered at ~20–23 ms P50 (addressed in v2.0.22):**
   - `TransitionOverlayView` used `LAYER_TYPE_HARDWARE` on a full-screen view invalidated every frame, forcing an offscreen GPU FBO copy on every frame.
   - `TransitionOverlayView.onDraw` allocated new `LinearGradient` shaders on every frame.
   - `PageTransitionCoordinator.captureBitmap` eagerly called `ensureSnapshotPool` on the first capture, allocating two full-screen bitmaps inside the tap frame instead of lazily allocating the second slot when needed.
