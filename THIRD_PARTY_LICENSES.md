# Third-Party Licenses & Font Attributions

BookFlow (`app.bookflow.reader`) is licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)** (`LICENSE`) effective `v2.20.0` (see `NOTICE`; releases `v2.19.0` and earlier remain irrevocably under `Apache-2.0`).  
In addition, BookFlow bundles open-source typography and software libraries whose respective licenses and notices are listed below.

---

## 1. Bundled Reading Fonts (SIL Open Font License 1.1)

All 11 reading font families packaged inside `android/reader/style/src/main/assets/fonts/` (sourced via Fontsource packages) are licensed under the **SIL Open Font License, Version 1.1 (`OFL-1.1`)**. Full per-family license texts are bundled offline in `android/reader/style/src/main/assets/licenses/fonts/` and can also be viewed inside the app via **About BookFlow -> Offline Bundled Fonts**.

| Font Family | Category | Package Reference | License | Bundled License File |
| :--- | :--- | :--- | :--- | :--- |
| **Literata** | Serif | `@fontsource-variable/literata@5.3.1` | OFL-1.1 | `literata-OFL-1.1.txt` |
| **Source Serif 4** | Serif | `@fontsource-variable/source-serif-4@5.3.2` | OFL-1.1 | `source-serif-4-OFL-1.1.txt` |
| **EB Garamond** | Serif | `@fontsource-variable/eb-garamond@5.3.1` | OFL-1.1 | `eb-garamond-OFL-1.1.txt` |
| **Lora** | Serif | `@fontsource-variable/lora@5.3.1` | OFL-1.1 | `lora-OFL-1.1.txt` |
| **Inter** | Sans-Serif | `@fontsource-variable/inter@5.3.1` | OFL-1.1 | `inter-OFL-1.1.txt` |
| **Noto Sans** | Sans-Serif | `@fontsource-variable/noto-sans@5.3.1` | OFL-1.1 | `noto-sans-OFL-1.1.txt` |
| **Roboto** | Sans-Serif | `@fontsource/roboto@5.3.1` | OFL-1.1 | `roboto-OFL-1.1.txt` |
| **Atkinson Hyperlegible** | Sans-Serif | `@fontsource/atkinson-hyperlegible@5.3.1` | OFL-1.1 | `atkinson-hyperlegible-OFL-1.1.txt` |
| **Nunito** | Rounded | `@fontsource-variable/nunito@5.3.1` | OFL-1.1 | `nunito-OFL-1.1.txt` |
| **JetBrains Mono** | Monospace | `@fontsource-variable/jetbrains-mono@5.3.1` | OFL-1.1 | `jetbrains-mono-OFL-1.1.txt` |
| **OpenDyslexic** | Accessibility | `@fontsource/opendyslexic@5.3.1` | OFL-1.1 | `opendyslexic-OFL-1.1.txt` |

*(No Reserved Font Names or modified font distributions are claimed by BookFlow beyond the original upstream Fontsource WOFF2 subsets.)*

---

## 2. Android Application Dependencies (`android/`)

| Component | Upstream Project | License |
| :--- | :--- | :--- |
| **Kotlin Standard Library & Coroutines** | JetBrains / Kotlin Foundation (`kotlinx-coroutines-android`, `kotlinx-coroutines-core`) | Apache-2.0 |
| **AndroidX Core, Lifecycle, Activity Compose** | Android Open Source Project (`androidx.core:core-ktx`, `androidx.lifecycle`, `androidx.activity:activity-compose`) | Apache-2.0 |
| **Jetpack Compose BOM, UI & Material 3** | Android Open Source Project (`androidx.compose.*`) | Apache-2.0 |
| **AndroidX WebKit** | Android Open Source Project (`androidx.webkit:webkit`) | Apache-2.0 |
| **jsoup HTML/XML Parser** | Jonathan Hedley (`org.jsoup:jsoup:1.24.1` in `:core:book`) | MIT |
| **JSON Reference Parser** | `org.json:json` (test dependency) | JSON License |
| **JUnit 4** | `junit:junit` (test dependency) | Eclipse Public License 1.0 (EPL-1.0) |

---

## 3. GitHub Pages Portal & Build Tooling (`src/`, `package.json`)

| Package | Usage | License |
| :--- | :--- | :--- |
| **React & React DOM** | GitHub Pages showcase UI (`src/`) | MIT |
| **Lucide React** | Vector UI icons (`lucide-react`) | ISC |
| **Tailwind CSS** | Utility styling (`tailwindcss`, `@tailwindcss/vite`) | MIT |
| **Vite & vite-plugin-pwa** | Static bundle & PWA manifest tooling | MIT |
| **esbuild & TypeScript** | WebView runtime bundle & static type checking | MIT / Apache-2.0 |
| **JSZip** | Unused dependency currently listed in `package.json` (no active imports; pending lockfile refresh) | MIT OR GPL-3.0-or-later |
