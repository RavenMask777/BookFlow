# Phase 1 Device Verification Protocol — Xiaomi Redmi Note 10T 5G

- **Primary Device:** Xiaomi Redmi Note 10T 5G (Android 13, 60 Hz & 90 Hz display modes).
- **Variant:** Side-by-side `.beta` APK (`app.bookflow.reader.beta`, debug-signed).
- **Always record:** Active display refresh rate (`60 Hz` or `90 Hz`), WebView provider/version (shown in prototype Benchmark JSON), corpus book, pagination mode, and transition mode.

## 1. Automated Prototype Benchmark Capture

1. Install `BookFlow-2.0-prototype-beta.apk` (built by `.github/workflows/build-beta-prototype.yml`).
2. Open Corpus II (`02-stress-long-chapter.epub`) or a real large `.epub` via **Open EPUB (SAF)**.
3. Set Redmi Note 10T 5G display refresh rate to **60 Hz** in Android Display Settings.
4. For each mode (`Proto A · Native Scroll`, `Proto A · JS Scroll`, `Proto B · Controlled`):
   - Open Prototype Controls → **Run 25-Turn Bench**
   - Open Prototype Controls → **Copy Bench JSON**
5. Switch display refresh rate to **90 Hz** and repeat step 4.
6. Run `adb shell dumpsys gfxinfo app.bookflow.reader.beta reset` before a manual 20-turn tap/swipe pass, then capture `adb shell dumpsys gfxinfo app.bookflow.reader.beta framestats`.

## 2. D-Pad & Hardware Key Emulation (No Physical Hardware)

```bash
adb shell input keyevent KEYCODE_DPAD_RIGHT
adb shell input keyevent KEYCODE_DPAD_LEFT
adb shell input keyevent KEYCODE_DPAD_CENTER
adb shell input keyevent KEYCODE_VOLUME_DOWN
adb shell input keyevent KEYCODE_VOLUME_UP
adb shell input keyevent KEYCODE_PAGE_DOWN
adb shell input keyevent KEYCODE_PAGE_UP
```

*Limitation:* `adb shell input keyevent` validates key routing, deterministic page step, and key-repeat throttling software logic, **not** physical switch debounce feel or e-ink ghosting (requires real D-pad/e-ink hardware if ever supported).

## 3. Pre-Phase 1 Legacy Origin (`https://localhost`) Exporter Spike

Tap **Prototype Controls → Legacy Spike** on the Redmi Note 10T 5G to verify whether the hidden `WebViewAssetLoader` on `https://localhost` initializes cleanly and reads IndexedDB `bookflow_offline_db` (reports `NO_LEGACY_DATA` on clean devices, or store counts if an earlier signed v1.6.0 origin exists).
