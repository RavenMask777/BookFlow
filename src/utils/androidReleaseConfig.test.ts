import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeAndroidVersionCode,
  patchAndroidBuildGradle,
  patchAndroidManifest,
} from './androidReleaseConfig';

test('computeAndroidVersionCode increments monotonically across semver releases', () => {
  const v132 = computeAndroidVersionCode('1.3.2');
  const v140 = computeAndroidVersionCode('1.4.0');
  const v141 = computeAndroidVersionCode('1.4.1');
  const v150 = computeAndroidVersionCode('1.5.0');
  const v160 = computeAndroidVersionCode('1.6.0');
  const v200 = computeAndroidVersionCode('v2.0.0');

  assert.equal(v132, 10302);
  assert.equal(v140, 10400);
  assert.equal(v141, 10401);
  assert.equal(v150, 10500);
  assert.equal(v160, 10600);
  assert.equal(v200, 20000);
  assert.ok(v140 > v132);
  assert.ok(v141 > v140);
  assert.ok(v150 > v141);
  assert.ok(v160 > v150);
  assert.ok(v200 > v160);
});

test('patchAndroidBuildGradle preserves applicationId, updates version, wires signing.gradle, and stays idempotent', () => {
  const sampleGroovy = `
android {
    defaultConfig {
        applicationId "app.bookflow.reader"
        versionCode 1
        versionName "1.0"
    }
}
dependencies {
    implementation project(':capacitor-android')
}
`;

  const once = patchAndroidBuildGradle(sampleGroovy, {
    versionCode: 10400,
    versionName: '1.4.0',
    isKotlinDsl: false,
  });

  assert.equal(once.includes('applicationId "app.bookflow.reader"'), true);
  assert.equal(once.includes('versionCode 10400'), true);
  assert.equal(once.includes('versionName "1.4.0"'), true);
  assert.equal(once.includes('androidx.media:media'), false);
  assert.equal(once.includes("apply from: '../../native-android/signing.gradle'"), true);

  // Must not duplicate dependencies or apply lines on repeated runs
  const twice = patchAndroidBuildGradle(once, {
    versionCode: 10400,
    versionName: '1.4.0',
    isKotlinDsl: false,
  });
  assert.equal(twice, once);
});

test('patchAndroidBuildGradle supports Kotlin DSL build.gradle.kts', () => {
  const sampleKts = `
android {
    defaultConfig {
        applicationId = "app.bookflow.reader"
        versionCode = 1
        versionName = "1.0"
    }
}
dependencies {
    implementation(project(":capacitor-android"))
}
`;

  const patched = patchAndroidBuildGradle(sampleKts, {
    versionCode: 10400,
    versionName: '1.4.0',
    isKotlinDsl: true,
  });

  assert.equal(patched.includes('applicationId = "app.bookflow.reader"'), true);
  assert.equal(patched.includes('versionCode = 10400'), true);
  assert.equal(patched.includes('versionName = "1.4.0"'), true);
  assert.equal(patched.includes('androidx.media:media'), false);
  assert.equal(patched.includes('apply(from = "../../native-android/signing.gradle.kts")'), true);
});

test('patchAndroidBuildGradle rejects unexpected applicationId changes', () => {
  const wrongAppIdGradle = `
android {
    defaultConfig {
        applicationId "com.other.app"
        versionCode 1
        versionName "1.0"
    }
}
`;
  assert.throws(
    () =>
      patchAndroidBuildGradle(wrongAppIdGradle, {
        versionCode: 10400,
        versionName: '1.4.0',
      }),
    /app\.bookflow\.reader/
  );
});

test('patchAndroidManifest keeps reader-only manifest clean without foreground media services or widgets', () => {
  const baseManifest = `<manifest><application android:label="BookFlow"></application></manifest>`;
  const once = patchAndroidManifest(baseManifest);
  assert.equal(once.includes('FOREGROUND_SERVICE_MEDIA_PLAYBACK'), false);
  assert.equal(once.includes('POST_NOTIFICATIONS'), false);
  assert.equal(once.includes('WidgetProvider'), false);
  assert.equal(once, baseManifest);
});

