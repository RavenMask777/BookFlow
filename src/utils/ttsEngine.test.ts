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
