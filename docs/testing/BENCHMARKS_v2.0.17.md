# Transition Benchmarks — v2.0.17

Recorded using BookFlow's built-in 25-turn transition benchmark, one mode at a time.

## Method

- **Device:** Xiaomi M2103K19I, Android 13 (API 33)
- **WebView:** 159.0.8154.58
- **Display:** 60 Hz nominal (frame budget: **16.67 ms**)
- **App:** v2.0.17 (`versionCode 20017`), EPUB-default font at 20 px
- **Fixture:** *Got Dropped into a Ghost Story* (7.6 MB)
- **Run config:** 25 turns per run, 320 ms target animation duration

### Caveats

- In **JS scroll**, the panel occasionally drops to 30 Hz mid-animation while reporting nominal `refreshRateHz: 60`; frames reported near 39 ms can reflect a missed frame at 30 Hz rather than a 60 Hz stall. `jankOver16Ms` is therefore not comparable across modes.
- The native-scroll mode does not record layout time (`Layout --`).
- 25 turns is a small sample; tail figures (`P99` / `Max`) carry real noise and should be read as indicators rather than certified frame rates.
- No GPU counters (`dumpsys gfxinfo ... framestats`) were captured in this run.

## Native Scroll (all five transitions)

| Mode | Frames | P50 (ms) | P90 (ms) | P99 (ms) | Jank | Turn P50 (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| Instant | 35 | **18.08** | 25.00 | 35.12 | 65.7% | **0.71** |
| Shift | 325 | 20.86 | **39.24** | **83.26** | **81.8%** | 372.5 |
| Slide | 353 | 22.73 | 39.73 | 84.15 | 99.4% | 369.1 |
| Fade | 255 | 22.92 | 90.49 | 143.23 | 94.5% | 380.5 |
| Curl | 284 | **23.80** | **97.16** | **145.96** | 99.6% | 367.8 |

Curl's maximum frame was 147.10 ms; Turn P99 ranged from 394 ms (Slide) to 425 ms (Shift).

## JS Scroll (all six transitions)

| Mode | Frames | P50 (ms) | P90 (ms) | P99 (ms) | Turn P50 (ms) | Turn P99 (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| Instant | 50 | **13.16** | **17.06** | 28.08 | **0.82** | 1.77 |
| Fade | 321 | 22.69 | **30.14** | 135.90 | 380.2 | 418.7 |
| Curl | 307 | 22.10 | 39.51 | 112.67 | 371.4 | 418.5 |
| Slide | 320 | 23.01 | 39.72 | 133.32 | 375.9 | **480.2** |
| Cover | 308 | 23.17 | 58.36 | 163.80 | 383.2 | 435.2 |
| Shift | 254 | 21.47 | **61.24** | 137.33 | 376.9 | 457.8 |

Instant's jank was 7 of 50 frames (**14%**). Cover's 210.18 ms max was the worst single frame recorded.

## Controlled Layout (all six transitions)

| Mode | Frames | P50 (ms) | P90 (ms) | P99 (ms) | Max (ms) | Turn P50 (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| Instant | 45 | **14.98** | **20.33** | 23.83 | 23.83 | **0.68** |
| Curl | 306 | 22.50 | 39.58 | 164.26 | **212.55** | 388.5 |
| Cover | 309 | 22.51 | 39.82 | 158.85 | **209.58** | 381.8 |
| Shift | 294 | 22.52 | 40.24 | **157.68** | 161.25 | **372.1** |
| Fade | 269 | 23.02 | 56.83 | 162.49 | 163.21 | 388.9 |
| Slide | 277 | 23.51 | **89.88** | 163.72 | 167.36 | 389.2 |

## Vertical Scroll (single baseline)

| Metric | Vertical scroll |
| :--- | ---: |
| Baseline P50 | **14.98 ms** |
| P90 / P99 | 23.23 / 27.79 ms |
| Jank over 16 ms | 22 of 58 frames (37.9%) |
| Turn time | 0.28 ms |

## Three Modes Compared

| Finding | Native scroll | JS scroll | Controlled |
| :--- | :--- | :--- | :--- |
| Baseline (Instant) P50 | 18.08 ms — over budget | **13.16 ms** — inside | 14.98 ms — inside |
| Baseline jank | 65.7% | **14%** | 24.4% |
| Animation overhead | +2.8 to +5.7 ms (graded) | +8.3 to +10.0 ms (uniform) | +7.5 to +8.5 ms (uniform) |
| Best P90 | Shift 39.24 ms | **Fade 30.14 ms** | Curl 39.58 ms |
| Worst P90 | Curl 97.16 ms | Shift 61.24 ms | Slide 89.88 ms |
| Animated median | 20.86–23.80 ms | 21.47–23.17 ms | 22.50–23.51 ms |
| Instant turn | 0.71 ms | 0.82 ms | 0.68 ms |
