import fs from 'node:fs';
import path from 'node:path';
import {
  BOOKFLOW_ANDROID_APP_ID,
  computeAndroidVersionCode,
  patchAndroidBuildGradle,
  patchAndroidManifest,
} from '../src/utils/androidReleaseConfig';

const rootDir = process.cwd();
const androidDir = path.join(rootDir, 'android');

if (!fs.existsSync(androidDir)) {
  console.error('android/ directory not found. Run `npx cap add android` first.');
  process.exit(1);
}

const capacitorConfig = JSON.parse(
  fs.readFileSync(path.join(rootDir, 'capacitor.config.json'), 'utf8')
) as { appId?: string };

if (capacitorConfig.appId !== BOOKFLOW_ANDROID_APP_ID) {
  console.error(
    `Expected capacitor.config.json appId="${BOOKFLOW_ANDROID_APP_ID}", found "${capacitorConfig.appId ?? 'missing'}".`
  );
  process.exit(1);
}

const pkgJson = JSON.parse(fs.readFileSync(path.join(rootDir, 'package.json'), 'utf8')) as {
  version?: string;
};
const rawVersion = (process.env.VERSION_NAME || pkgJson.version || '1.0.0').replace(/^v/i, '');
const versionName = rawVersion.replace(/[^0-9.]/g, '') || '1.0.0';
const computedVersionCode = computeAndroidVersionCode(versionName);
const envVersionCode = process.env.VERSION_CODE ? Number.parseInt(process.env.VERSION_CODE, 10) : NaN;
const versionCode = Number.isInteger(envVersionCode) && envVersionCode >= computedVersionCode
  ? envVersionCode
  : computedVersionCode;

// 1. Copy BookFlow monochrome launcher icons into all Android mipmap densities
for (const dir of ['mipmap-mdpi', 'mipmap-hdpi', 'mipmap-xhdpi', 'mipmap-xxhdpi', 'mipmap-xxxhdpi']) {
  const targetDir = path.join(androidDir, 'app/src/main/res', dir);
  fs.mkdirSync(targetDir, { recursive: true });
  fs.copyFileSync(path.join(rootDir, 'public/pwa-192x192.png'), path.join(targetDir, 'ic_launcher.png'));
  fs.copyFileSync(path.join(rootDir, 'public/pwa-192x192.png'), path.join(targetDir, 'ic_launcher_round.png'));
  fs.copyFileSync(
    path.join(rootDir, 'public/pwa-maskable-512x512.png'),
    path.join(targetDir, 'ic_launcher_foreground.png')
  );
}

// 2. Copy native Java classes & XML resources (MainActivity + BookFlowTts plugin/service/widget)
fs.cpSync(path.join(rootDir, 'native-android/java'), path.join(androidDir, 'app/src/main/java'), {
  recursive: true,
  force: true,
});
for (const resSub of ['drawable', 'layout', 'xml']) {
  const srcRes = path.join(rootDir, 'native-android/res', resSub);
  const dstRes = path.join(androidDir, 'app/src/main/res', resSub);
  if (fs.existsSync(srcRes)) {
    fs.mkdirSync(dstRes, { recursive: true });
    fs.cpSync(srcRes, dstRes, { recursive: true, force: true });
  }
}

// 3. Patch build.gradle(.kts) with versionCode, versionName, androidx.media, and signing.gradle
let patchedGradleCount = 0;
for (const gradleName of ['build.gradle', 'build.gradle.kts']) {
  const gradlePath = path.join(androidDir, 'app', gradleName);
  if (!fs.existsSync(gradlePath)) continue;
  const original = fs.readFileSync(gradlePath, 'utf8');
  const updated = patchAndroidBuildGradle(original, {
    versionCode,
    versionName,
    isKotlinDsl: gradleName.endsWith('.kts'),
    expectedAppId: BOOKFLOW_ANDROID_APP_ID,
  });
  fs.writeFileSync(gradlePath, updated, 'utf8');
  patchedGradleCount += 1;
}

if (patchedGradleCount === 0) {
  console.error('Could not find android/app/build.gradle or build.gradle.kts to configure release signing.');
  process.exit(1);
}

// 4. Patch AndroidManifest.xml with TTS permissions, service, and widget receiver
const manifestPath = path.join(androidDir, 'app/src/main/AndroidManifest.xml');
if (fs.existsSync(manifestPath)) {
  const originalManifest = fs.readFileSync(manifestPath, 'utf8');
  fs.writeFileSync(manifestPath, patchAndroidManifest(originalManifest), 'utf8');
}

console.log(
  `Configured BookFlow Android project (appId=${BOOKFLOW_ANDROID_APP_ID}, versionName=${versionName}, versionCode=${versionCode})`
);

