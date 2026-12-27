# BookFlow Releasing & Pre-Release Promotion Guide

BookFlow uses a **3-tier release pipeline** so public users only receive device-verified stable builds on `main`:

1. **`dev` branch (Daily Debug CI):** Every push or pull request to `dev` runs `android-ci.yml` (unit tests, security gate, bridge contract check, Android Lint, EPUBCheck 5.3) and uploads the side-by-side **`BookFlow-debug-ci-apk`** (`app.bookflow.reader.debug`).
2. **Pre-release tags (`-alpha.N`, `-beta.N`, `-rc.N`):** Pushing a pre-release tag on `dev` runs `release-apk.yml`, signs with the permanent release keystore, verifies manifest/permissions/certificate, and publishes a **GitHub Pre-release** (`prerelease: true`, `make_latest: false`) named `BookFlow-vX.Y.Z-<stage>.N-universal.apk`.
3. **Stable `main` branch (`vX.Y.Z`):** Only merged after real-device verification. Pushing a clean tag `vX.Y.Z` publishes the **Latest** public APK (`make_latest: true`), and pushing to `main` deploys the GitHub Pages showcase (`deploy-pages.yml` **never** runs on `dev`).

---

## `versionCode` Scheme (Strictly Monotonic After `v2.22.0`)

Historical stable releases through `v2.22.0` keep their shipped legacy codes (`1.6.0` → `10600`, `2.22.0` → `22200`). Starting after `v2.22.0`, every release uses the 2-digit stage slot formula:

```text
versionCode = major * 1_000_000 + minor * 10_000 + patch * 100 + stage
```

| Channel | Tag Pattern | Stage Slot | Example | `versionCode` |
| :--- | :--- | :---: | :--- | :---: |
| Alpha | `vX.Y.Z-alpha.N` (`N = 1..29`) | `N` | `v2.23.0-alpha.1` | `2230001` |
| Beta | `vX.Y.Z-beta.N` (`N = 1..29`) | `30 + N` | `v2.23.0-beta.1` | `2230031` |
| Release Candidate | `vX.Y.Z-rc.N` (`N = 1..38`) | `60 + N` | `v2.23.0-rc.1` | `2230061` |
| Stable Patch | `v2.22.1` | `99` | `v2.22.1` | `2220199` |
| Stable Minor | `v2.23.0` | `99` | `v2.23.0` | `2230099` |

Upgrade order is strictly monotonic: `22200 < 2220199 < 2230001 < 2230031 < 2230061 < 2230099`.

> **Downgrade warning for pre-release testers:** Signed pre-release APKs use the real `app.bookflow.reader` package ID. Android forbids downgrading back to stable without uninstalling (which wipes local app data). Export a `.json` backup before testing a pre-release, or test daily changes with `BookFlow-debug-ci-apk` (`.debug`, side-by-side).

---

## Promotion Checklist (`dev` → Pre-release → Stable `main`)

1. **Develop & verify on `dev`**
   - Push changes to `dev`.
   - Confirm `Android CI & Runtime Tests` passes and install **`BookFlow-debug-ci-apk`** side-by-side if testing daily work.
2. **Cut a signed Pre-release candidate from `dev`**
   - Tag `vX.Y.Z-rc.1` (or `-alpha.1` / `-beta.1`) on the verified `dev` commit and push the tag.
   - `release-apk.yml` automatically prepends the downgrade warning banner, validates monotonicity across **all** prior releases & pre-releases, skips requiring `README.md` / Pages to advertise the pre-release as Latest, and publishes a **Pre-release** (`make_latest: false`).
3. **Real-device gate (Xiaomi M2103K19I)**
   - Verify R8 release build (`minifyEnabled + shrinkResources`), clean in-place upgrade over the previous stable APK, animation modes, editing workflows, zero-network behavior, and 7-mode benchmark telemetry.
   - If fixes are needed, commit to `dev` and push `vX.Y.Z-rc.2` (etc.).
4. **Promote to `main` (stable docs bump)**
   - Update all stable version sources to `X.Y.Z` (`versionCode` per formula above):
     - `package.json`
     - `android/app/build.gradle.kts`
     - `src/utils/releaseHelpers.ts`
     - `README.md` (badge, download link, APK name, version code)
     - `CHANGELOG.md` (newest heading)
     - `RELEASE_NOTES.md` (title & notes)
   - Run `node scripts/check-version-sync.mjs --allow-ahead` (confirm all 8 sources agree).
   - Merge `dev` → `main` via PR (recommended: protect `main` with required CI status checks).
5. **Tag & publish stable public release**
   - Tag clean `vX.Y.Z` on `main` and push the tag.
   - `release-apk.yml` verifies strict sync, builds the signed universal APK, and publishes **Latest** (`make_latest: true`).
   - `deploy-pages.yml` deploys the updated GitHub Pages site from `main` automatically.
