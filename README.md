# BookFlow — Offline EPUB Reader (PWA + Android APK)

BookFlow is a minimalist, offline-first EPUB reader inspired by Moon+ Reader Pro and Lithium, with local IndexedDB storage, finger-following 3D page curl & vertical pull-to-load chapters, customizable typography/themes, custom selection handles & lookup menu, term/name replacement glossaries, reading stats calendar, and EPUB image gallery export.

---

## 1. Local Development & Verification

```bash
bun install
bun run dev       # Starts dev server on http://localhost:3000
bun run lint      # Runs TypeScript typechecking (tsc --noEmit)
bun run build     # Builds offline production PWA into dist/
```

Run unit tests:

```bash
bun x tsx --test src/utils/epubParser.test.ts src/utils/pageCurlMath.test.ts src/utils/pullPhysics.test.ts src/utils/readerFeatures.test.ts src/utils/textEngine.test.ts
```

---

## 2. Deploy Live PWA to GitHub Pages

1. Push this repository to GitHub (`main` branch):
   ```bash
   git init
   git add .
   git commit -m "Release BookFlow EPUB reader"
   git branch -M main
   git remote add origin https://github.com/<your-username>/<your-repo>.git
   git push -u origin main
   ```
2. On GitHub, open **Settings → Pages → Build and deployment → Source** and select **GitHub Actions** (required once before the first `deploy-pages` run succeeds, unless you configure an admin PAT in `PAGES_ADMIN_TOKEN`).
3. The included `.github/workflows/deploy-pages.yml` workflow automatically runs typechecks, unit tests, builds `dist/` with the correct repository base path (`VITE_BASE_PATH`), and publishes the installable offline PWA to `https://<your-username>.github.io/<your-repo>/`.

---

## 3. Build & Release Downloadable Android APK

The included `.github/workflows/release-apk.yml` workflow wraps the offline `dist/` bundle in Capacitor Android (`app.bookflow.reader`) with immersive edge-to-edge full-screen reading and publishes an `.apk` directly to **GitHub Releases**:

- **Option A — Tag Push**:
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```
- **Option B — Manual Run**:
  Open **Actions → Build & Release Android APK → Run workflow** on GitHub.

### Optional: Production Keystore Signing
Without extra secrets, the workflow builds an installable **sideload APK** (`BookFlow-v*.apk`) attached to the GitHub Release and workflow artifacts. To sign with your own release keystore, add these 4 repository secrets under **Settings → Secrets and variables → Actions**:
- `ANDROID_KEYSTORE_BASE64` (base64-encoded `.jks`/`.keystore` file)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`
