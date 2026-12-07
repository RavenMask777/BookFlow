import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeSleepTimerRemainingMs,
  createSleepTimerState,
  normalizeTtsVoices,
  pickBestVoiceForLanguage,
  prepareChapterTtsData,
  resolveCallInterruptionTransition,
  resolveEffectiveTtsLanguage,
  splitParagraphIntoSentencesWithOffsets,
  splitSpeakableChunks,
  TtsVoiceDescriptor,
} from './ttsEngine';

test('prepareChapterTtsData segments reader-order sentences across inline tags & entities cleanly', () => {
  const html = `
    <h2>Chapter One</h2>
    <p><span class="bf-bionic-head">Dr.</span> <a data-epub-href="bio.xhtml">Vance</a> paused &mdash; then spoke! Next came silence.</p>
    <p hidden>Hidden secret should never be spoken.</p>
    <nav epub:type="toc"><ol><li>Skip TOC</li></ol></nav>
    <script>console.log("ignore")</script>
  `;
  const prep = prepareChapterTtsData(html, 0);
  assert.equal(prep.segments.length, 3);
  assert.equal(prep.segments[0].text, 'Chapter One');
  assert.equal(prep.segments[0].isHeading, true);
  assert.equal(prep.segments[1].text.includes('Dr. Vance paused — then spoke!'), true);
  assert.equal(prep.segments[2].text, 'Next came silence.');
  assert.equal(prep.markedHtml.includes('data-tts-seg='), true);
  assert.equal(prep.markedHtml.includes('Hidden secret'), true);
  assert.equal(prep.segments.some((s) => s.text.includes('Hidden secret')), false);
  assert.equal(prep.segments.some((s) => s.text.includes('Skip TOC')), false);
  assert.equal(prep.segments.some((s) => s.text.includes('console.log')), false);
});

test('prepareChapterTtsData handles empty, image-only, and CJK chapters safely', () => {
  const emptyPrep = prepareChapterTtsData('<div class="bf-cover-page"><img src="cover.png" alt="Cover"/></div>', 0);
  assert.equal(emptyPrep.segments.length, 0);

  const cjkPrep = prepareChapterTtsData('<p>夜が明けた。静かな朝だった！</p>', 1);
  assert.equal(cjkPrep.segments.length, 2);
  assert.equal(cjkPrep.segments[0].text, '夜が明けた。');
  assert.equal(cjkPrep.segments[1].text, '静かな朝だった！');
});

test('splitParagraphIntoSentencesWithOffsets respects decimals and abbreviations', () => {
  const res = splitParagraphIntoSentencesWithOffsets('Mr. Smith paid $3.14 for 2 books. Then he left.');
  assert.equal(res.length, 2);
  assert.equal(res[0].text, 'Mr. Smith paid $3.14 for 2 books.');
  assert.equal(res[1].text, 'Then he left.');
});

test('splitSpeakableChunks splits long segments at clause/word boundaries without cutting words', () => {
  const longText =
    'A remarkably clear narration tests long clauses, multiple commas, and calm pacing across paragraphs without dropping words; every piece must remain intact when split for mobile synthesizers across Android devices.';
  const chunks = splitSpeakableChunks(longText, 90);
  assert.ok(chunks.length >= 2);
  assert.ok(chunks.every((c) => c.length <= 90));
  assert.equal(chunks.join(' '), longText);
});

test('resolveEffectiveTtsLanguage and pickBestVoiceForLanguage report exact vs fallback match honestly', () => {
  const autoBook = resolveEffectiveTtsLanguage('auto', 'fr_FR');
  assert.equal(autoBook.effectiveLang, 'fr-FR');
  assert.equal(autoBook.source, 'book-metadata');

  const voices: TtsVoiceDescriptor[] = [
    { id: 'v_en', name: 'English US', lang: 'en-US', engineId: 'system', localService: true, isDefault: true },
    { id: 'v_fr', name: 'French CA', lang: 'fr-CA', engineId: 'system', localService: true },
  ];

  const baseMatch = pickBestVoiceForLanguage(voices, 'fr-FR');
  assert.equal(baseMatch.voice?.id, 'v_fr');
  assert.equal(baseMatch.matchQuality, 'base');

  const fallbackMatch = pickBestVoiceForLanguage(voices, 'ja-JP');
  assert.equal(fallbackMatch.voice?.id, 'v_en');
  assert.equal(fallbackMatch.matchQuality, 'fallback');
});

test('resolveCallInterruptionTransition enforces safe manual vs auto call resume policy', () => {
  const startCall = resolveCallInterruptionTransition({
    event: 'call_started',
    currentStatus: 'speaking',
    wasPlayingBeforeInterruption: false,
    resumePolicy: 'auto',
    hasAudioFocus: true,
    sessionValid: true,
  });
  assert.equal(startCall.nextStatus, 'paused');
  assert.equal(startCall.wasPlayingBeforeCall, true);

  const manualResume = resolveCallInterruptionTransition({
    event: 'call_ended',
    currentStatus: 'paused',
    wasPlayingBeforeInterruption: true,
    resumePolicy: 'manual',
    hasAudioFocus: true,
    sessionValid: true,
  });
  assert.equal(manualResume.shouldAutoResume, false);
  assert.equal(manualResume.nextStatus, 'paused');

  const autoResumeNoFocus = resolveCallInterruptionTransition({
    event: 'call_ended',
    currentStatus: 'paused',
    wasPlayingBeforeInterruption: true,
    resumePolicy: 'auto',
    hasAudioFocus: false,
    sessionValid: true,
  });
  assert.equal(autoResumeNoFocus.shouldAutoResume, false);

  const autoResumeOk = resolveCallInterruptionTransition({
    event: 'call_ended',
    currentStatus: 'paused',
    wasPlayingBeforeInterruption: true,
    resumePolicy: 'auto',
    hasAudioFocus: true,
    sessionValid: true,
  });
  assert.equal(autoResumeOk.shouldAutoResume, true);
  assert.equal(autoResumeOk.nextStatus, 'speaking');
});

test('SleepTimer tracks remaining duration against wall-clock epochs cleanly', () => {
  const timer = createSleepTimerState('b1', 'duration', 15, 1_000_000);
  assert.equal(computeSleepTimerRemainingMs(timer, 1_000_000), 900_000);
  assert.equal(computeSleepTimerRemainingMs(timer, 1_300_000), 600_000);
  assert.equal(computeSleepTimerRemainingMs(timer, 2_000_000), 0);
});

test('normalizeTtsVoices deduplicates identical voices and ensures unique IDs for colliding voiceURIs', () => {
  const raw: TtsVoiceDescriptor[] = [
    { id: 'Bosnian Bosnia & Herzegovina', name: 'Bosnian Bosnia & Herzegovina', lang: 'bs-BA', engineId: 'system', localService: true },
    { id: 'Bosnian Bosnia & Herzegovina', name: 'Bosnian Bosnia & Herzegovina', lang: 'bs-BA', engineId: 'system', localService: true, isDefault: true },
    { id: 'Serbian Serbia', name: 'Serbian Serbia', lang: 'sr-RS', engineId: 'system', localService: true },
    { id: 'Serbian Serbia', name: 'Serbian Serbia', lang: 'sr_RS', engineId: 'system', localService: true },
    { id: 'Chinese Hong Kong', name: 'Chinese Hong Kong', lang: 'zh-HK', engineId: 'system', localService: true },
    { id: 'Chinese Hong Kong', name: 'Chinese Hong Kong', lang: 'yue-HK', engineId: 'system', localService: true },
    { id: 'Chinese Macao', name: 'Chinese Macao', lang: 'zh-MO', engineId: 'system', localService: true },
    { id: 'Chinese Macao', name: 'Chinese Macao', lang: 'zh-MO', engineId: 'system', localService: false },
  ];

  const normalized = normalizeTtsVoices(raw);
  // Exact duplicates (Bosnian x2, Serbian x2 normalized bs-BA/sr-RS) collapse to 1 each;
  // distinct-lang/localService entries (Chinese Hong Kong x2, Chinese Macao x2) remain distinct with unique IDs.
  assert.equal(normalized.length, 6);
  const ids = normalized.map((v) => v.id);
  assert.equal(new Set(ids).size, normalized.length);
  const bosnian = normalized.find((v) => v.name === 'Bosnian Bosnia & Herzegovina');
  assert.equal(bosnian?.isDefault, true);
  const hkPick = pickBestVoiceForLanguage(normalized, 'yue-HK');
  assert.equal(hkPick.voice?.lang, 'yue-HK');
});

test('Opt-in TTS defaults are false on fresh installs & legacy upgrades while preserving saved voice/rate prefs', async () => {
  const { DEFAULT_TTS_SETTINGS, sanitizeReaderSettings } = await import('./themes');
  assert.equal(DEFAULT_TTS_SETTINGS.enabled, false);
  assert.equal(DEFAULT_TTS_SETTINGS.showNotification, false);
  assert.equal(DEFAULT_TTS_SETTINGS.lockScreenControls, false);
  assert.equal(DEFAULT_TTS_SETTINGS.allowBackgroundPlayback, false);

  // Legacy settings stored before opt-in flags existed
  const upgraded = sanitizeReaderSettings({
    tts: {
      engineId: 'com.google.android.tts',
      voiceUri: 'en-us-x-sfg-local',
      language: 'en-US',
      rate: 1.4,
      pitch: 1.1,
      highlightSpokenText: false,
      autoScrollFollow: true,
      resumeAfterCallPolicy: 'manual',
      defaultSleepTimerMinutes: 30,
      usePerBookOverrides: false,
    } as never,
  });

  assert.equal(upgraded.tts.enabled, false);
  assert.equal(upgraded.tts.showNotification, false);
  assert.equal(upgraded.tts.lockScreenControls, false);
  assert.equal(upgraded.tts.allowBackgroundPlayback, false);
  assert.equal(upgraded.tts.voiceUri, 'en-us-x-sfg-local');
  assert.equal(upgraded.tts.rate, 1.4);
  assert.equal(upgraded.tts.pitch, 1.1);
  assert.equal(upgraded.tts.resumeAfterCallPolicy, 'manual');
  assert.equal(upgraded.tts.defaultSleepTimerMinutes, 30);
});

test('resolveTtsSessionPolicy enforces strict opt-in notification, MediaSession, and foreground gating', async () => {
  const { resolveTtsSessionPolicy } = await import('./ttsEngine');

  // Even if sub-toggles are true, disabled master switch or preview or idle state blocks notification & MediaSession
  const disabledPolicy = resolveTtsSessionPolicy(
    { enabled: false, showNotification: true, lockScreenControls: true, allowBackgroundPlayback: true },
    'speaking',
    true,
    false
  );
  assert.equal(disabledPolicy.hasActiveSession, false);
  assert.equal(disabledPolicy.shouldPublishNotification, false);
  assert.equal(disabledPolicy.shouldActivateMediaSession, false);
  assert.equal(disabledPolicy.shouldRunForegroundService, false);

  const previewPolicy = resolveTtsSessionPolicy(
    { enabled: true, showNotification: true, lockScreenControls: true, allowBackgroundPlayback: true },
    'speaking',
    true,
    true
  );
  assert.equal(previewPolicy.hasActiveSession, false);
  assert.equal(previewPolicy.shouldPublishNotification, false);
  assert.equal(previewPolicy.shouldActivateMediaSession, false);

  const idlePolicy = resolveTtsSessionPolicy(
    { enabled: true, showNotification: true, lockScreenControls: true, allowBackgroundPlayback: true },
    'idle',
    false,
    false
  );
  assert.equal(idlePolicy.shouldPublishNotification, false);
  assert.equal(idlePolicy.shouldActivateMediaSession, false);

  // Foreground-only reading with TTS enabled, notification OFF, lockScreen OFF, background OFF
  const silentActive = resolveTtsSessionPolicy(
    { enabled: true, showNotification: false, lockScreenControls: false, allowBackgroundPlayback: false },
    'speaking',
    true,
    false
  );
  assert.equal(silentActive.hasActiveSession, true);
  assert.equal(silentActive.shouldPublishNotification, false);
  assert.equal(silentActive.shouldActivateMediaSession, false);
  assert.equal(silentActive.shouldRunForegroundService, false);
  assert.equal(silentActive.shouldKeepScreenAwake, true);

  // Background playback requires notification, without MediaSession if lockScreenControls is false
  const bgNoLockscreen = resolveTtsSessionPolicy(
    { enabled: true, showNotification: false, lockScreenControls: false, allowBackgroundPlayback: true },
    'paused',
    true,
    false
  );
  assert.equal(bgNoLockscreen.shouldRunForegroundService, true);
  assert.equal(bgNoLockscreen.shouldPublishNotification, true);
  assert.equal(bgNoLockscreen.shouldActivateMediaSession, false);
  assert.equal(bgNoLockscreen.shouldKeepScreenAwake, false);
});

test('resolveCallInterruptionTransition never auto-resumes when disabled or idle', () => {
  const disabledCallEnd = resolveCallInterruptionTransition({
    event: 'call_ended',
    currentStatus: 'disabled',
    wasPlayingBeforeInterruption: true,
    resumePolicy: 'auto',
    hasAudioFocus: true,
    sessionValid: true,
  });
  assert.equal(disabledCallEnd.shouldAutoResume, false);
  assert.equal(disabledCallEnd.nextStatus, 'disabled');

  const idleCallStart = resolveCallInterruptionTransition({
    event: 'call_started',
    currentStatus: 'idle',
    wasPlayingBeforeInterruption: false,
    resumePolicy: 'auto',
    hasAudioFocus: true,
    sessionValid: true,
  });
  assert.equal(idleCallStart.shouldAutoResume, false);
  assert.equal(idleCallStart.wasPlayingBeforeCall, false);
  assert.equal(idleCallStart.nextStatus, 'idle');
});

test('prepareChapterTtsData preserves HTML entities across multi-sentence tokens cleanly and quickly', () => {
  const html = `
    <p>&ldquo;First sentence &mdash; with entities&#8217; intact.&rdquo; Second sentence&#x2026; Third! And a stray &amp; middle.</p>
  `;
  const prep = prepareChapterTtsData(html, 2);
  assert.equal(prep.segments.length, 3);
  assert.equal(prep.segments[0].text, '“First sentence — with entities’ intact.”');
  assert.equal(prep.segments[1].text, 'Second sentence… Third!');
  assert.equal(prep.segments[2].text, 'And a stray & middle.');
  // Every entity stays intact (never split mid-entity)
  assert.equal(prep.markedHtml.includes('&ldquo;'), true);
  assert.equal(prep.markedHtml.includes('&mdash;'), true);
  assert.equal(prep.markedHtml.includes('&#8217;'), true);
  assert.equal(prep.markedHtml.includes('&#x2026;'), true);
  assert.equal(prep.markedHtml.includes('&amp;'), true);

  // Stress check: 5,000 paragraphs must complete quickly without multi-second stall
  const bigPara = '<p>&ldquo;Hello &mdash; world.&rdquo; Another quick sentence here.</p>';
  const bigHtml = bigPara.repeat(5000);
  const t0 = performance.now();
  const bigPrep = prepareChapterTtsData(bigHtml, 0);
  const elapsed = performance.now() - t0;
  assert.equal(bigPrep.segments.length, 10000);
  assert.ok(elapsed < 2000, `Expected 5,000 paragraphs under 2000ms, got ${elapsed.toFixed(1)}ms`);
});

test('ttsBridge handles both synchronous and Promise Capacitor addListener handles cleanly', async () => {
  const { ttsBridge } = await import('./ttsEngine');
  const prevWindow = (globalThis as { window?: unknown }).window;

  try {
    // Case 1: Capacitor 9 native-bridge style synchronous return { remove } (no .then/.catch)
    let syncRemoved = 0;
    const listenerHolder: { current: ((ev: { type: string; bookId?: string }) => void) | null } = {
      current: null,
    };
    (globalThis as { window?: unknown }).window = {
      Capacitor: {
        isNativePlatform: () => true,
        Plugins: {
          BookFlowTts: {
            addListener: (_name: string, fn: (ev: { type: string; bookId?: string }) => void) => {
              listenerHolder.current = fn;
              return {
                remove: () => {
                  syncRemoved += 1;
                },
              };
            },
            syncPolicy: () => undefined,
            stop: () => undefined,
          },
        },
      },
    };

    const seenSync: string[] = [];
    const unsubSync = ttsBridge.subscribeNativeEvents((ev) => seenSync.push(ev.type));
    await Promise.resolve();
    listenerHolder.current?.({ type: 'actionPlay', bookId: 'b1' });
    assert.deepEqual(seenSync, ['actionPlay']);
    unsubSync();
    assert.equal(syncRemoved, 1);
    await ttsBridge.syncPolicy({
      ttsEnabled: false,
      showNotification: false,
      lockScreenControls: false,
      allowBackgroundPlayback: false,
    });
    await ttsBridge.stop(true);

    // Case 2: Async Promise<{ remove }> return with immediate dispose before resolution
    let asyncRemoved = 0;
    (globalThis as { window?: unknown }).window = {
      Capacitor: {
        isNativePlatform: () => true,
        Plugins: {
          BookFlowTts: {
            addListener: async () => ({
              remove: async () => {
                asyncRemoved += 1;
              },
            }),
          },
        },
      },
    };

    const unsubAsync = ttsBridge.subscribeNativeEvents(() => {});
    unsubAsync();
    await new Promise((r) => setTimeout(r, 10));
    assert.equal(asyncRemoved, 1);
  } finally {
    if (prevWindow === undefined) {
      delete (globalThis as { window?: unknown }).window;
    } else {
      (globalThis as { window?: unknown }).window = prevWindow;
    }
  }
});
