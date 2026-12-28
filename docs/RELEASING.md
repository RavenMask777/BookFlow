# BookFlow Releasing & Pre-Release Promotion Guide (`main`-Only)

BookFlow stays **100% on the `main` branch** and uses **tag-based pre-releases** so public users only receive device-verified stable builds while daily work stays safe:

1. **Daily `main` commits (Debug CI):** Every push or pull request to `main` touching Android/scripts/docs runs `android-ci.yml` (unit tests, security gate, bridge contract check, Android Lint, EPUBCheck 5.3) and uploads the side-by-side **`BookFlow-debug-ci-apk`** (`app.bookflow.reader.debug`).
2. **Pre-release tags (`-alpha.N`, `-beta.N`, `-rc.N` on `main`):** Pushing a pre-release tag on `main` runs `release-apk.yml`, injects the tag's `versionName`/`versionCode` at Gradle build time, signs with the permanent release keystore, verifies manifest/permissions/certificate, and publishes a **GitHub Pre-release** (`prerelease: true`, `make_latest: false`) named `BookFlow-vX.Y.Z-<stage>.N-universal.apk`. Public docs (`package.json`, `README.md`, `CHANGELOG.md`, `RELEASE_NOTES.md`, `src/utils/releaseHelpers.ts`) stay locked to the current stable version.
3. **Stable release tags (`vX.Y.Z` on `main`):** Only tagged after real-device verification. Pushing a clean `vX.Y.Z` tag publishes the **Latest** public APK (`make_latest: true`) and automatically triggers `deploy-pages.yml` to redeploy the live GitHub Pages site (`deploy-pages.yml` **never** runs on normal pushes or pre-releases).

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

## `main`-Only Release Checklist

1. **Develop directly on `main`**
   - Commit changes to `main` (AI Studio syncs directly to `main`).
   - Confirm `Android CI & Runtime Tests` passes and test daily work with the side-by-side **`BookFlow-debug-ci-apk`** (`app.bookflow.reader.debug`).
2. **Tag a signed Pre-release on `main`**
   - Tag `vX.Y.Z-alpha.1` (or `-beta.1` / `-rc.1`) on `main` and push the tag.
   - `release-apk.yml` bypasses requiring public docs to match the pre-release, passes `BOOKFLOW_VERSION_NAME` / `BOOKFLOW_VERSION_CODE` straight into Gradle, prepends the downgrade warning banner, validates monotonicity across **all** prior releases & pre-releases, and publishes a **Pre-release** (`make_latest: false`). The live GitHub Pages site remains untouched.
3. **Real-device gate (Xiaomi M2103K19I)**
   - Verify R8 release build (`minifyEnabled + shrinkResources`), clean in-place upgrade over the previous stable APK, animation modes, editing workflows, zero-network behavior, and 7-mode benchmark telemetry.
   - If fixes are needed, commit to `main` and push the next pre-release tag (e.g., `vX.Y.Z-rc.2`).
4. **Bump stable release docs on `main`**
   - When ready for public release, update all stable version sources to `X.Y.Z` (`versionCode` per formula above):
     - `package.json`
     - `android/app/build.gradle.kts`
     - `src/utils/releaseHelpers.ts`
     - `README.md` (badge, download link, APK name, version code)
     - `CHANGELOG.md` (newest heading)
     - `RELEASE_NOTES.md` (title & notes)
   - Run `node scripts/check-version-sync.mjs --allow-ahead` (confirm all 8 sources agree).
5. **Tag & publish stable public release**
   - Push clean tag `vX.Y.Z` on `main`.
   - `release-apk.yml` enforces strict version sync, builds the signed universal APK, and publishes **Latest** (`make_latest: true`).
   - Publishing the non-prerelease GitHub Release automatically triggers `deploy-pages.yml` to update `https://ravenmask777.github.io/BookFlow/`.
