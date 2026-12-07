export const BOOKFLOW_ANDROID_APP_ID = 'app.bookflow.reader';

export interface AndroidProjectPatchOptions {
  versionCode: number;
  versionName: string;
  isKotlinDsl?: boolean;
  expectedAppId?: string;
}

/**
 * Computes a deterministic monotonically increasing Android versionCode from semver.
 * Example: 1.3.2 -> 10302, 1.4.0 -> 10400, 1.4.1 -> 10401, 1.5.0 -> 10500.
 */
export function computeAndroidVersionCode(rawVersion: string): number {
  const cleaned = (rawVersion || '1.0.0').replace(/^v/i, '').replace(/[^0-9.]/g, '') || '1.0.0';
  const parts = cleaned.split('.').map((part) => Math.max(0, parseInt(part, 10) || 0));
  const major = parts[0] || 0;
  const minor = parts[1] || 0;
  const patch = parts[2] || 0;
  return Math.max(1, major * 10000 + minor * 100 + patch);
}

/**
 * Patches Capacitor-generated android/app/build.gradle(.kts) idempotently:
 * - Preserves applicationId (default app.bookflow.reader).
 * - Updates versionCode and versionName.
 * - Ensures androidx.media:media dependency for BookFlowTtsService.
 * - Applies native-android/signing.gradle(.kts) so release builds always use the permanent keystore.
 */
export function patchAndroidBuildGradle(
  gradleContent: string,
  options: AndroidProjectPatchOptions
): string {
  const isKts = Boolean(options.isKotlinDsl);
  const expectedAppId = options.expectedAppId ?? BOOKFLOW_ANDROID_APP_ID;
  let out = gradleContent;

  const appIdMatch = out.match(/applicationId\s*=?\s*["']([^"']+)["']/);
  if (!appIdMatch || appIdMatch[1] !== expectedAppId) {
    throw new Error(
      `Expected Android applicationId "${expectedAppId}", found "${appIdMatch?.[1] ?? 'missing'}". Refusing to alter package identity.`
    );
  }

  if (!/(versionCode\s*=?\s*)\d+/.test(out)) {
    throw new Error('Could not locate versionCode in Android build.gradle.');
  }
  if (!/(versionName\s*=?\s*)"[^"]+"/.test(out)) {
    throw new Error('Could not locate versionName in Android build.gradle.');
  }

  out = out.replace(/(versionCode\s*=?\s*)\d+/, `$1${options.versionCode}`);
  out = out.replace(/(versionName\s*=?\s*)"[^"]+"/, `$1"${options.versionName}"`);

  if (!out.includes('androidx.media:media')) {
    const depLine = isKts
      ? '    implementation("androidx.media:media:1.7.0")\n'
      : "    implementation 'androidx.media:media:1.7.0'\n";
    out = out.replace(/dependencies\s*\{/, `dependencies {\n${depLine}`);
  }

  const signingMarker = isKts ? 'native-android/signing.gradle.kts' : 'native-android/signing.gradle';
  if (!out.includes(signingMarker)) {
    const applyLine = isKts
      ? '\napply(from = "../../native-android/signing.gradle.kts")\n'
      : "\napply from: '../../native-android/signing.gradle'\n";
    out = `${out.trimEnd()}${applyLine}`;
  }

  return out;
}

const REQUIRED_MANIFEST_PERMISSIONS = [
  'android.permission.FOREGROUND_SERVICE',
  'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK',
  'android.permission.POST_NOTIFICATIONS',
  'android.permission.WAKE_LOCK',
  'android.permission.READ_PHONE_STATE',
];

/**
 * Patches AndroidManifest.xml idempotently with foreground TTS permissions, service, and widget receiver.
 */
export function patchAndroidManifest(manifestContent: string): string {
  let out = manifestContent;

  for (const perm of REQUIRED_MANIFEST_PERMISSIONS) {
    if (!out.includes(perm)) {
      out = out.replace(
        /<application\b/,
        `    <uses-permission android:name="${perm}" />\n\n    <application`
      );
    }
  }

  if (!out.includes('BookFlowTtsService')) {
    const components = `
        <service
            android:name="app.bookflow.reader.tts.BookFlowTtsService"
            android:enabled="true"
            android:exported="false"
            android:foregroundServiceType="mediaPlayback" />

        <receiver
            android:name="app.bookflow.reader.tts.BookFlowTtsWidgetProvider"
            android:exported="true"
            android:label="BookFlow Read Aloud">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/bookflow_tts_widget_info" />
        </receiver>
`;
    out = out.replace('</application>', `${components}    </application>`);
  }

  return out;
}
