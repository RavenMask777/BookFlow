# BookFlowTts — native Android TTS bridge (optional)

BookFlow is a web app (React + Vite) wrapped by Capacitor. A WebView can only see
the browser's own voices through the Web Speech API — it **cannot** list the TTS
engines installed on the phone. This plugin is what makes the TTS settings screen
show real Android engines: Google Speech Services, Samsung TTS, eSpeak, Pico, or
whatever else is installed.

Without the plugin BookFlow still narrates, using the Web Speech API, and the TTS
screen says so plainly instead of pretending native engines are visible.

## Files

| File | Purpose |
| --- | --- |
| `src/main/java/com/bookflow/tts/BookFlowTtsPlugin.java` | Capacitor plugin: engine list, voice list, speak, stop, open TTS settings |
| `src/main/java/com/bookflow/tts/TtsPlaybackService.java` | Foreground service with notification + lock-screen controls |
| `src/main/AndroidManifest.snippet.xml` | Permissions and service/plugin declarations to merge |

The JavaScript side is already written and detects the plugin at runtime
(`src/utils/ttsNative.ts`). Nothing else in the app needs changing.

## Install

```bash
# 1. Add the Android platform if the project does not have one yet
npx cap add android

# 2. Copy the plugin sources into the generated app
mkdir -p android/app/src/main/java/com/bookflow/tts
cp android-plugin/src/main/java/com/bookflow/tts/*.java \
   android/app/src/main/java/com/bookflow/tts/

# 3. Register the plugin in MainActivity
#    android/app/src/main/java/.../MainActivity.java
#      public class MainActivity extends BridgeActivity {
#          @Override
#          public void onCreate(Bundle savedInstanceState) {
#              registerPlugin(BookFlowTtsPlugin.class);
#              super.onCreate(savedInstanceState);
#          }
#      }
#    add: import com.bookflow.tts.BookFlowTtsPlugin;

# 4. Merge the manifest entries (see AndroidManifest.snippet.xml), then
npx cap sync android
```

`androidx.core` is already a dependency of every Capacitor Android project, so
`NotificationCompat` needs no extra Gradle change. `TtsPlaybackService` also uses
`androidx.media.app.NotificationCompat.MediaStyle`; if Gradle reports it missing,
add `implementation "androidx.media:media:1.7.0"` to
`android/app/build.gradle`.

## Behaviour the JS layer expects

- `listEngines()` → `{ engines: [{ id, name, isDefault }] }`
- `listVoices({ engineId })` → `{ voices: [{ id, name, lang, isDefault }] }`
- `speak({ text, engineId, voiceId, lang, rate, pitch, volume })` → resolves once,
  with `{ outcome: 'end' | 'error' | 'interrupted' }`. The JS narrator chains one
  utterance at a time, so this must never queue.
- `stop()`, `pause()`, `resume()` → resolved immediately. Pause is implemented on
  the JS side by cancelling and re-speaking the current sentence, because Android's
  `TextToSpeech` has no pause primitive.
- `openSystemTtsSettings()` → opens Android's TTS output settings.

## Status: not built or run here

These files were written without an Android SDK or a device, so they are
**uncompiled and unverified**. Before shipping:

1. `npx cap sync android && cd android && ./gradlew assembleDebug` — fix any
   compile errors reported.
2. On a device: open a book → Options → TTS → *Speech engine*. You should see
   every installed engine, with the system default marked.
3. Install a second engine (e.g. eSpeak) and confirm it appears and speaks.
4. Test `TtsPlaybackService`: start narration, lock the screen, use the
   notification's play/pause/next/stop, then confirm the notification disappears
   after Stop.

If the service is not wired yet, narration still works while the app is in the
foreground, and the web layer's Media Session + wake lock cover the PWA build.
