# Disclaimer & Privacy Statement

## 1. Strictly Offline Privacy Guarantee
BookFlow (`app.bookflow.reader`) is designed as an **offline-first local EPUB reader**:
- **Zero network permissions**: `INTERNET`, `ACCESS_NETWORK_STATE`, background sync services, push notifications, and analytics SDKs are completely absent from `android/app/src/main/AndroidManifest.xml` (verified via `aapt2` in CI on every release).
- **Local storage only**: Your EPUB files, reading progress, bookmarks, highlights, study notes, glossary replacement rules, custom fonts, and backups remain stored locally on your device unless you explicitly choose to share or export a file through Android's system share/save dialogs.

---

## 2. User-Supplied Content & EPUB Editing / Export
- **User Responsibility**: BookFlow does not host, sell, or distribute copyrighted books. Aside from the bundled public-domain/original sample EPUBs included for testing, users are solely responsible for ensuring they have the legal right to open, modify, or export any `.epub` or custom font files they import.
- **Non-Destructive Exports**: BookFlow's **Edit / Replace Terms & Export EPUB** engine leaves your original imported `.epub` file untouched and writes edits strictly to the newly exported `.epub` copy you choose to save. Always keep a copy of original archives before overwriting files externally.

---

## 3. Software Warranty Disclaimer
BookFlow is open-source software licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)** (`LICENSE`) effective `v2.20.0` (releases `v2.19.0` and earlier remain irrevocably under **Apache License, Version 2.0**; see `NOTICE`). Unless required by applicable law or agreed to in writing, the application, source code, documentation, and prebuilt APKs are provided **"AS IS"**, **WITHOUT WARRANTY OF ANY KIND**, express or implied, including merchantability, fitness for a particular purpose, or non-infringement.

---

## 4. Android Sideloading & Google Play Protect Notice
Adding open-source license files (`LICENSE`, `THIRD_PARTY_LICENSES.md`) and a disclaimer ensures full transparency and licensing compliance for users and contributors, **but open-source licenses do not disable Google Play Protect scanning on Android**.

On Android devices with Google Play Services enabled:
- Any `.apk` downloaded outside the Google Play Store (including direct GitHub Releases APKs) may prompt Google Play Protect to run a quick pre-install app scan or display a standard verification prompt.
- This behavior is controlled by Android Package Installer and Google Play Protect—not by repository license files.
- Because every public BookFlow release (`app.bookflow.reader`) is built cleanly with zero network permissions and signed with the same permanent release certificate (`SHA-256` verified in CI), once scanned or approved during installation, subsequent upgrades (`v1.6.0 -> v2.0.0 -> v2.0.24+`) update directly in-place without uninstalling or losing data.
