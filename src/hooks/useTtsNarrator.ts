/**
 * BookFlow narration controller.
 *
 * Owns the whole TTS session for one open book: the sentence queue, chapter
 * transitions, highlighting, auto-scroll, progress persistence, the sleep timer
 * and the media-session / lock-screen integration.
 *
 * Position model (shared by playback, highlighting and resume):
 *   bookId -> chapterIndex -> blockIndex -> sentenceIndex
 * never a raw character offset into the book.
 *
 * Only one utterance is in flight at a time; the next one is chained from the
 * `onend` of the previous. That is what prevents overlapping speech when the
 * user taps controls repeatedly.
 */

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { BookRecord, ChapterData, ReadingMode, TtsProgress, TtsSettings } from '../types/bookflow';
import {
  BROWSER_ENGINE_ID,
  MAX_TTS_PITCH,
  MAX_TTS_RATE,
  MIN_TTS_PITCH,
  MIN_TTS_RATE,
  SpeakRequest,
  TtsVoiceInfo,
  isTtsSupported,
  listTtsVoices,
  pickVoiceForLanguage,
  primaryLanguage,
  speakOnce,
  stopSpeaking,
  diagnoseTts,
  describeTtsProblem,
  TtsDiagnostics,
} from '../utils/ttsEngine';
import {
  TtsChapterSegments,
  buildChapterSegments,
  chapterFraction,
  chunkForSpeech,
  findSentenceIndex,
} from '../utils/ttsSegments';
import {
  addNativeMediaActionListener,
  addNativeSessionListeners,
  ensureNotificationPermission,
  hasNativeSession,
  startNativePlaybackService,
  pauseNativeSession,
  startNativeSession,
  stopNativePlaybackService,
  stopNativeSession,
  updateNativePlaybackService,
} from '../utils/ttsNative';
import {
  clearTtsHighlight,
  highlightSpokenSegment,
  installInteractionTracking,
  scrollSegmentIntoView,
} from '../utils/ttsHighlight';

export type TtsStatus = 'idle' | 'initializing' | 'playing' | 'paused' | 'error';

export type TtsSleepMode = 'off' | 'duration' | 'chapter-end';

export interface TtsSleepState {
  mode: TtsSleepMode;
  /** Chosen duration in minutes (only meaningful for mode === 'duration'). */
  minutes: number;
  endsAt: number | null;
  remainingMs: number | null;
}

export interface UseTtsNarratorOptions {
  book: BookRecord;
  chapters: ChapterData[];
  chapterIndex: number;
  readingMode: ReadingMode;
  /** Resolved TTS settings (global defaults, or the book's own preferences). */
  tts: TtsSettings;
  /** Visual prose container, used for highlighting and auto-scroll. */
  containerRef: React.RefObject<HTMLDivElement | null>;
  /** The element that actually scrolls in Scroll mode. */
  scrollContainerRef?: React.RefObject<HTMLDivElement | null>;
  onRequestChapter: (index: number) => void;
  onSaveProgress: (progress: TtsProgress) => void;
  onToast?: (message: string) => void;
  onOpenSettings?: () => void;
  /** Persist a new speech rate chosen from the floating player. */
  onUpdateSpeed?: (rate: number) => void;
}

/**
 * The sleep *choice* is app-wide and sticky: picking "end of chapter" keeps
 * applying to every chapter until the user picks Off. Only the countdown of a
 * duration timer is per session — it restarts each time playback starts.
 */
const SLEEP_MODE_STORAGE_KEY = 'bf_tts_sleep_mode';

interface SleepModeRecord {
  mode: TtsSleepMode;
  minutes: number;
}

function readSleepMode(): SleepModeRecord | null {
  if (typeof localStorage === 'undefined') return null;
  try {
    const raw = localStorage.getItem(SLEEP_MODE_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as SleepModeRecord;
    if (!parsed || (parsed.mode !== 'duration' && parsed.mode !== 'chapter-end')) return null;
    const minutes = Number(parsed.minutes);
    return {
      mode: parsed.mode,
      minutes: Number.isFinite(minutes) && minutes > 0 ? minutes : 15,
    };
  } catch {
    return null;
  }
}

function writeSleepMode(record: SleepModeRecord | null): void {
  if (typeof localStorage === 'undefined') return;
  try {
    if (!record) localStorage.removeItem(SLEEP_MODE_STORAGE_KEY);
    else localStorage.setItem(SLEEP_MODE_STORAGE_KEY, JSON.stringify(record));
  } catch {
    // Storage may be blocked; the mode still works for this session.
  }
}

export function useTtsNarrator(options: UseTtsNarratorOptions) {
  const {
    book,
    chapters,
    chapterIndex,
    readingMode,
    tts,
    containerRef,
    scrollContainerRef,
    onRequestChapter,
    onSaveProgress,
    onToast,
    onUpdateSpeed,
  } = options;

  const [status, setStatus] = useState<TtsStatus>('idle');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [position, setPosition] = useState({ chapterIndex: 0, blockIndex: 0, sentenceIndex: 0 });
  const [sentenceText, setSentenceText] = useState('');
  const [voices, setVoices] = useState<TtsVoiceInfo[]>([]);
  const [voicesLoading, setVoicesLoading] = useState(false);
  const [sleep, setSleep] = useState<TtsSleepState>(() => {
    const saved = readSleepMode();
    return {
      mode: saved?.mode ?? 'off',
      minutes: saved?.minutes ?? 15,
      endsAt: null,
      remainingMs: null,
    };
  });
  const [progressPercent, setProgressPercent] = useState(0);
  const [diagnostics, setDiagnostics] = useState<TtsDiagnostics | null>(null);

  const statusRef = useRef<TtsStatus>('idle');
  statusRef.current = status;

  const ttsRef = useRef(tts);
  ttsRef.current = tts;

  const chapterIndexRef = useRef(chapterIndex);
  chapterIndexRef.current = chapterIndex;

  const chaptersRef = useRef(chapters);
  chaptersRef.current = chapters;

  const voicesRef = useRef<TtsVoiceInfo[]>([]);
  voicesRef.current = voices;

  const runIdRef = useRef(0);
  const cursorRef = useRef({ chapterIndex: 0, sentenceIndex: 0 });
  const pendingAdvanceRef = useRef<{ chapter: number; sentence: number } | null>(null);
  const segmentsRef = useRef<Map<number, TtsChapterSegments>>(new Map());
  const sleepRef = useRef<TtsSleepState>({
    mode: 'off',
    minutes: 15,
    endsAt: null,
    remainingMs: null,
  });
  sleepRef.current = sleep;
  const consecutiveErrorsRef = useRef(0);
  const wakeLockRef = useRef<{ release: () => Promise<void> } | null>(null);
  const savedProgressRef = useRef<TtsProgress | null>(null);
  const lastPersistRef = useRef(0);

  /* ---------------------------------------------------------------- */
  /* Segmentation cache                                               */
  /* ---------------------------------------------------------------- */

  const segmentsForChapter = useCallback((index: number): TtsChapterSegments => {
    const cached = segmentsRef.current.get(index);
    if (cached) return cached;
    const chapter = chaptersRef.current[index];
    const built = buildChapterSegments(chapter?.htmlContent || '');
    segmentsRef.current.set(index, built);
    return built;
  }, []);

  useEffect(() => {
    // New book, or chapters re-imported: drop every cached segmentation.
    segmentsRef.current.clear();
  }, [book.id, chapters.length]);

  /* ---------------------------------------------------------------- */
  /* Voices                                                           */
  /* ---------------------------------------------------------------- */

  const refreshVoices = useCallback(async () => {
    setVoicesLoading(true);
    try {
      const list = await listTtsVoices(ttsRef.current.engineId);
      setVoices(list);
    } finally {
      setVoicesLoading(false);
    }
  }, []);

  useEffect(() => {
    void refreshVoices();
  }, [refreshVoices, tts.engineId]);

  const resolvedLanguage = useMemo(() => {
    if (tts.language && tts.language !== 'auto') return tts.language;
    return book.language || 'en';
  }, [tts.language, book.language]);

  const activeVoice = useMemo(() => {
    const explicit = tts.voiceId ? voices.find((v) => v.id === tts.voiceId) : null;
    if (explicit) return explicit;
    return pickVoiceForLanguage(voices, resolvedLanguage);
  }, [voices, tts.voiceId, resolvedLanguage]);

  const buildSpeakRequest = useCallback(
    (text: string): SpeakRequest => ({
      text,
      engineId: ttsRef.current.engineId || BROWSER_ENGINE_ID,
      voiceId: activeVoice?.id || '',
      lang: activeVoice?.lang || resolvedLanguage,
      rate: Math.min(MAX_TTS_RATE, Math.max(MIN_TTS_RATE, ttsRef.current.rate)),
      pitch: Math.min(MAX_TTS_PITCH, Math.max(MIN_TTS_PITCH, ttsRef.current.pitch)),
      volume: typeof ttsRef.current.volume === 'number' ? ttsRef.current.volume : 1,
    }),
    [activeVoice, resolvedLanguage]
  );

  /* ---------------------------------------------------------------- */
  /* Progress + highlight                                             */
  /* ---------------------------------------------------------------- */

  const persistProgress = useCallback(
    (chapter: number, blockIndex: number, sentenceIndex: number, force = false) => {
      const now = Date.now();
      if (!force && now - lastPersistRef.current < 800) return;
      lastPersistRef.current = now;
      const segments = segmentsForChapter(chapter);
      onSaveProgress({
        bookId: book.id,
        chapterIndex: chapter,
        blockIndex,
        sentenceIndex,
        totalBlocks: segments.blocks.length,
        updatedAt: now,
      });
    },
    [book.id, onSaveProgress, segmentsForChapter]
  );

  const applyHighlight = useCallback(
    (chapter: number, blockIndex: number, sentenceIndex: number, text: string) => {
      const current = ttsRef.current;
      if (!current.highlightEnabled) {
        clearTtsHighlight(containerRef.current);
        return;
      }
      const segments = segmentsForChapter(chapter);
      const sentence =
        segments.sentences.find(
          (s) => s.blockIndex === blockIndex && s.sentenceIndex === sentenceIndex
        ) || null;
      const paragraphOnly = current.highlightMode === 'paragraph' || !sentence;
      const result = highlightSpokenSegment({
        container: containerRef.current,
        blockIndex,
        charStart: sentence?.charStart,
        charEnd: sentence?.charEnd,
        expectedText: text,
        paragraphOnly,
      });
      if (current.autoScroll && readingMode === 'vertical') {
        scrollSegmentIntoView(result.element, { scroller: scrollContainerRef?.current ?? null });
      }
    },
    [containerRef, readingMode, scrollContainerRef, segmentsForChapter]
  );

  /* ---------------------------------------------------------------- */
  /* Sleep timer                                                      */
  /* ---------------------------------------------------------------- */

  const pauseRef = useRef<() => void>(() => undefined);

  /** Select Off / 5–60 min / end-of-chapter. The choice sticks across sessions. */
  const setSleepMode = useCallback(
    (mode: TtsSleepMode, minutes?: number) => {
      if (mode === 'off') {
        setSleep({ mode: 'off', minutes: sleepRef.current.minutes, endsAt: null, remainingMs: null });
        writeSleepMode(null);
        return;
      }
      if (mode === 'chapter-end') {
        setSleep({ mode: 'chapter-end', minutes: sleepRef.current.minutes, endsAt: null, remainingMs: null });
        writeSleepMode({ mode: 'chapter-end', minutes: sleepRef.current.minutes });
        return;
      }
      const chosen = Number(minutes);
      const safeMinutes = Number.isFinite(chosen) && chosen > 0 ? chosen : sleepRef.current.minutes || 15;
      const playing = statusRef.current === 'playing';
      const endsAt = playing ? Date.now() + safeMinutes * 60_000 : null;
      setSleep({
        mode: 'duration',
        minutes: safeMinutes,
        endsAt,
        remainingMs: playing ? safeMinutes * 60_000 : null,
      });
      writeSleepMode({ mode: 'duration', minutes: safeMinutes });
    },
    []
  );

  /** Called on every play so a duration timer restarts with each listening session. */
  const armSleepForPlayback = useCallback(() => {
    const current = sleepRef.current;
    if (current.mode !== 'duration') return;
    const endsAt = Date.now() + current.minutes * 60_000;
    setSleep({
      mode: 'duration',
      minutes: current.minutes,
      endsAt,
      remainingMs: current.minutes * 60_000,
    });
  }, []);

  useEffect(() => {
    if (sleep.mode !== 'duration' || !sleep.endsAt) return;
    const tick = () => {
      const endsAt = sleepRef.current.endsAt;
      if (!endsAt) return;
      const remaining = endsAt - Date.now();
      if (remaining <= 0) {
        // Keep the mode: the next play restarts the same countdown.
        setSleep((prev) => ({ ...prev, endsAt: null, remainingMs: null }));
        pauseRef.current();
        onToast?.('Sleep timer finished — narration paused');
        return;
      }
      setSleep((prev) => (prev.mode === 'duration' ? { ...prev, remainingMs: remaining } : prev));
    };
    tick();
    const id = window.setInterval(tick, 1000);
    return () => window.clearInterval(id);
  }, [sleep.mode, sleep.endsAt, onToast]);

  /* ---------------------------------------------------------------- */
  /* Wake lock + media session                                        */
  /* ---------------------------------------------------------------- */

  const releaseWakeLock = useCallback(() => {
    const lock = wakeLockRef.current;
    wakeLockRef.current = null;
    if (lock) void lock.release().catch(() => undefined);
  }, []);

  const requestWakeLock = useCallback(() => {
    const nav = navigator as Navigator & {
      wakeLock?: { request: (type: 'screen') => Promise<{ release: () => Promise<void> }> };
    };
    if (!nav.wakeLock || wakeLockRef.current) return;
    nav.wakeLock
      .request('screen')
      .then((lock) => {
        wakeLockRef.current = lock;
      })
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    const session = navigator.mediaSession;
    try {
      session.metadata = new MediaMetadata({
        title: book.title || 'BookFlow',
        artist: book.author || 'BookFlow narration',
        album: chapters[position.chapterIndex]?.title || book.title || '',
      });
    } catch {
      // MediaMetadata may be unavailable; playback still works.
    }
  }, [book.title, book.author, chapters, position.chapterIndex]);

  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    const session = navigator.mediaSession;
    try {
      session.playbackState = status === 'playing' ? 'playing' : status === 'paused' ? 'paused' : 'none';
    } catch {
      // Ignore: some WebViews expose a partial Media Session API.
    }
  }, [status]);

  /* ---------------------------------------------------------------- */
  /* Foreground service + notification                                */
  /* ---------------------------------------------------------------- */

  const serviceStartedRef = useRef(false);
  const nativeRunRef = useRef<{ chapter: number; startSentence: number; runId: number } | null>(null);

  useEffect(() => {
    const chapterTitle = chaptersRef.current[position.chapterIndex]?.title || '';
    if (status === 'playing' || status === 'paused') {
      const state = {
        title: book.title || 'BookFlow',
        artist: book.author || '',
        chapter: chapterTitle,
        playing: status === 'playing',
      };
      if (!serviceStartedRef.current) {
        serviceStartedRef.current = true;
        // Ask for POST_NOTIFICATIONS before the service tries to show controls.
        void ensureNotificationPermission().then(() => startNativePlaybackService(state));
      } else {
        void updateNativePlaybackService(state);
      }
    } else if (serviceStartedRef.current) {
      serviceStartedRef.current = false;
      void stopNativePlaybackService();
    }
  }, [status, position.chapterIndex, book.title, book.author]);

  /* ---------------------------------------------------------------- */
  /* Core speech loop                                                 */
  /* ---------------------------------------------------------------- */

  const setActiveChapter = useCallback((index: number) => {
    cursorRef.current = { ...cursorRef.current, chapterIndex: index };
  }, []);

  const speakLoop = useCallback(
    async (startChapter: number, startSentence: number) => {
      const runId = ++runIdRef.current;
      const isCurrentRun = () => runId === runIdRef.current;

      let chapter = startChapter;
      let sentenceIndex = startSentence;
      consecutiveErrorsRef.current = 0;

      while (isCurrentRun()) {
        if (chapter < 0 || chapter >= chaptersRef.current.length) {
          setStatus('idle');
          setSentenceText('');
          clearTtsHighlight(containerRef.current);
          releaseWakeLock();
          return;
        }

        const segments = segmentsForChapter(chapter);

        if (segments.sentences.length === 0) {
          // Image-only or empty chapter: never get stuck on it.
          onToast?.(`Nothing readable in "${chaptersRef.current[chapter]?.title || 'this chapter'}" — skipping`);
          chapter += 1;
          sentenceIndex = 0;
          continue;
        }

        if (sentenceIndex >= segments.sentences.length) {
          // End of chapter.
          if (sleepRef.current.mode === 'chapter-end') {
            // Mode stays active: every chapter end stops until the user picks Off.
            setStatus('paused');
            onToast?.('Stopped at the end of the chapter');
            releaseWakeLock();
            return;
          }
          if (chapter + 1 >= chaptersRef.current.length) {
            setStatus('idle');
            setSentenceText('');
            clearTtsHighlight(containerRef.current);
            onToast?.('Finished the book');
            releaseWakeLock();
            persistProgress(chapter, segments.blocks.length - 1, 0, true);
            return;
          }
          const nextChapter = chapter + 1;
          pendingAdvanceRef.current = { chapter: nextChapter, sentence: 0 };
          setActiveChapter(nextChapter);
          setPosition({ chapterIndex: nextChapter, blockIndex: 0, sentenceIndex: 0 });
          onRequestChapter(nextChapter);
          return; // resumed by the chapterIndex effect once React re-renders
        }

        const sentence = segments.sentences[sentenceIndex];
        cursorRef.current = { chapterIndex: chapter, sentenceIndex };
        setPosition({
          chapterIndex: chapter,
          blockIndex: sentence.blockIndex,
          sentenceIndex: sentence.sentenceIndex,
        });
        setSentenceText(sentence.text);
        applyHighlight(chapter, sentence.blockIndex, sentence.sentenceIndex, sentence.text);
        persistProgress(chapter, sentence.blockIndex, sentence.sentenceIndex);

        const chapterFractionNow = chapterFraction(segments, sentence.blockIndex);
        setProgressPercent(
          ((chapter + chapterFractionNow) / Math.max(1, chaptersRef.current.length)) * 100
        );

        const chunks = chunkForSpeech(sentence.text);
        let interrupted = false;
        for (const chunk of chunks) {
          if (!isCurrentRun()) return;
          const outcome = await speakOnce(buildSpeakRequest(chunk));
          if (!isCurrentRun()) return;
          if (outcome === 'interrupted') {
            interrupted = true;
            break;
          }
          if (outcome === 'error') {
            consecutiveErrorsRef.current += 1;
            if (consecutiveErrorsRef.current >= 2) {
              setStatus('error');
              setErrorMessage(
                'The speech engine stopped responding. Try another voice or engine in TTS settings.'
              );
              clearTtsHighlight(containerRef.current);
              releaseWakeLock();
              return;
            }
            break;
          }
          consecutiveErrorsRef.current = 0;
        }
        if (interrupted) return;
        sentenceIndex += 1;
      }
    },
    [
      applyHighlight,
      buildSpeakRequest,
      containerRef,
      onRequestChapter,
      onToast,
      persistProgress,
      releaseWakeLock,
      segmentsForChapter,
      setActiveChapter,
    ]
  );

  /* ---------------------------------------------------------------- */
  /* Public controls                                                  */
  /* ---------------------------------------------------------------- */

  const stop = useCallback(() => {
    runIdRef.current += 1;
    pendingAdvanceRef.current = null;
    nativeRunRef.current = null;
    void stopNativeSession();
    stopSpeaking();
    clearTtsHighlight(containerRef.current);
    releaseWakeLock();
    setStatus('idle');
    setSentenceText('');
    setErrorMessage(null);
    // Cancel any running countdown but keep the chosen mode for next time.
    setSleep((prev) => ({ ...prev, endsAt: null, remainingMs: null }));
  }, [containerRef, releaseWakeLock]);

  const pause = useCallback(() => {
    runIdRef.current += 1;
    nativeRunRef.current = null;
    void pauseNativeSession();
    stopSpeaking();
    releaseWakeLock();
    setStatus('paused');
    // The cursor keeps the current sentence, so resume re-speaks exactly it.
  }, [releaseWakeLock]);

  pauseRef.current = pause;

  const refreshDiagnostics = useCallback(async () => {
    const diag = await diagnoseTts();
    setDiagnostics(diag);
    return diag;
  }, []);

  /**
   * Hand the rest of the chapter to native code. Native owns the queue from here,
   * so narration keeps going when Android suspends the WebView; progress comes
   * back as events.
   */
  const runNativeChapter = useCallback(
    async (chapter: number, startSentence: number) => {
      const segments = segmentsForChapter(chapter);
      const remaining = segments.sentences.slice(startSentence);
      if (remaining.length === 0) {
        setStatus('idle');
        return;
      }

      const runId = ++runIdRef.current;
      nativeRunRef.current = { chapter, startSentence, runId };

      const first = segments.sentences[startSentence];
      if (first) {
        cursorRef.current = { chapterIndex: chapter, sentenceIndex: startSentence };
        setPosition({
          chapterIndex: chapter,
          blockIndex: first.blockIndex,
          sentenceIndex: first.sentenceIndex,
        });
        setSentenceText(first.text);
        applyHighlight(chapter, first.blockIndex, first.sentenceIndex, first.text);
        persistProgress(chapter, first.blockIndex, first.sentenceIndex, true);
      }

      const started = await startNativeSession({
        sentences: remaining.map((s) => s.text),
        startIndex: 0,
        engineId: ttsRef.current.engineId,
        voiceId: activeVoice?.id || '',
        lang: activeVoice?.lang || resolvedLanguage,
        rate: Math.min(MAX_TTS_RATE, Math.max(MIN_TTS_RATE, ttsRef.current.rate)),
        pitch: Math.min(MAX_TTS_PITCH, Math.max(MIN_TTS_PITCH, ttsRef.current.pitch)),
        volume: typeof ttsRef.current.volume === 'number' ? ttsRef.current.volume : 1,
      });

      if (!started) {
        // Native session refused to start: fall back to the JS queue.
        void speakLoop(chapter, startSentence);
      }
    },
    [
      activeVoice,
      applyHighlight,
      persistProgress,
      resolvedLanguage,
      segmentsForChapter,
      speakLoop,
    ]
  );

  const startAt = useCallback(
    (chapter: number, sentenceIndex: number) => {
      const webEngineWithoutVoices =
        ttsRef.current.engineId === BROWSER_ENGINE_ID && voicesRef.current.length === 0;

      if (!isTtsSupported() || webEngineWithoutVoices) {
        // Ask the platform why, instead of blaming the user's device.
        setStatus('initializing');
        void diagnoseTts().then((diag) => {
          setDiagnostics(diag);
          if (diag.supported) {
            setErrorMessage(null);
            setStatus('playing');
            requestWakeLock();
            void speakLoop(chapter, sentenceIndex);
            return;
          }
          setStatus('error');
          setErrorMessage(describeTtsProblem(diag));
          onToast?.(
            diag.problem === 'plugin-missing'
              ? 'This build has no speech bridge — open TTS settings for details'
              : 'No usable speech engine found — open TTS settings for details'
          );
        });
        return;
      }
      setErrorMessage(null);
      setStatus('playing');
      requestWakeLock();
      armSleepForPlayback();
      if (hasNativeSession()) {
        void runNativeChapter(chapter, sentenceIndex);
        return;
      }
      void speakLoop(chapter, sentenceIndex);
    },
    [armSleepForPlayback, onToast, requestWakeLock, runNativeChapter, speakLoop]
  );

  const resume = useCallback(() => {
    if (statusRef.current === 'error') {
      startAt(cursorRef.current.chapterIndex, cursorRef.current.sentenceIndex);
      return;
    }
    startAt(cursorRef.current.chapterIndex, cursorRef.current.sentenceIndex);
  }, [startAt]);

  /** Start from the reader's current chapter, at the last spoken sentence if any. */
  const play = useCallback(() => {
    if (statusRef.current === 'playing') {
      pause();
      return;
    }
    if (statusRef.current === 'paused') {
      resume();
      return;
    }
    const saved = savedProgressRef.current;
    const chapter = chapterIndexRef.current;
    const segments = segmentsForChapter(chapter);
    let startSentence = 0;
    if (saved && saved.chapterIndex === chapter && ttsRef.current.resumeBehavior === 'resume') {
      const found = findSentenceIndex(segments, saved.blockIndex, saved.sentenceIndex);
      startSentence = Math.max(0, found);
    }
    setActiveChapter(chapter);
    startAt(chapter, startSentence);
  }, [pause, resume, segmentsForChapter, setActiveChapter, startAt]);

  const toggle = useCallback(() => {
    if (statusRef.current === 'playing') pause();
    else if (statusRef.current === 'paused') resume();
    else play();
  }, [pause, play, resume]);

  const seekToSentence = useCallback(
    (chapter: number, flatSentenceIndex: number, autoplay: boolean) => {
      const segments = segmentsForChapter(chapter);
      const clamped = Math.min(Math.max(0, flatSentenceIndex), Math.max(0, segments.sentences.length - 1));
      const sentence = segments.sentences[clamped];
      setActiveChapter(chapter);
      setPosition({
        chapterIndex: chapter,
        blockIndex: sentence?.blockIndex || 0,
        sentenceIndex: sentence?.sentenceIndex || 0,
      });
      setSentenceText(sentence?.text || '');
      if (sentence) {
        applyHighlight(chapter, sentence.blockIndex, sentence.sentenceIndex, sentence.text);
        persistProgress(chapter, sentence.blockIndex, sentence.sentenceIndex, true);
      }
      if (chapter !== chapterIndexRef.current) {
        // The chapter change re-renders the reader; the effect below starts
        // playback at the requested sentence once the new chapter is mounted.
        pendingAdvanceRef.current = autoplay ? { chapter, sentence: clamped } : null;
        if (!autoplay) {
          runIdRef.current += 1;
          stopSpeaking();
          setStatus('paused');
        }
        onRequestChapter(chapter);
        return;
      }
      if (autoplay) startAt(chapter, clamped);
      else {
        runIdRef.current += 1;
        stopSpeaking();
        setStatus('paused');
      }
    },
    [applyHighlight, onRequestChapter, persistProgress, segmentsForChapter, setActiveChapter, startAt]
  );

  const flatIndexForPosition = useCallback(
    (chapter: number) => {
      const segments = segmentsForChapter(chapter);
      return findSentenceIndex(
        segments,
        cursorRef.current.chapterIndex === chapter ? position.blockIndex : 0,
        position.sentenceIndex
      );
    },
    [position.blockIndex, position.sentenceIndex, segmentsForChapter]
  );

  /** Next/previous move by readable paragraph, then into the next chapter. */
  const goToAdjacentBlock = useCallback(
    (direction: 1 | -1) => {
      const chapter = chapterIndexRef.current;
      const segments = segmentsForChapter(chapter);
      const currentBlock = position.blockIndex;
      const targetBlock = currentBlock + direction;

      if (targetBlock >= 0 && targetBlock < segments.blocks.length) {
        const first = segments.sentences.findIndex((s) => s.blockIndex === targetBlock);
        if (first >= 0) {
          seekToSentence(chapter, first, statusRef.current === 'playing');
          return;
        }
      }
      const nextChapter = chapter + direction;
      if (nextChapter < 0 || nextChapter >= chaptersRef.current.length) {
        onToast?.(direction > 0 ? 'End of book' : 'Start of book');
        return;
      }
      const nextSegments = segmentsForChapter(nextChapter);
      const firstBlockSentence = nextSegments.sentences.findIndex(
        (s) => s.blockIndex === (direction > 0 ? 0 : Math.max(0, nextSegments.blocks.length - 1))
      );
      seekToSentence(nextChapter, Math.max(0, firstBlockSentence), statusRef.current === 'playing');
    },
    [onToast, position.blockIndex, segmentsForChapter, seekToSentence]
  );

  const nextParagraph = useCallback(() => goToAdjacentBlock(1), [goToAdjacentBlock]);
  const prevParagraph = useCallback(() => goToAdjacentBlock(-1), [goToAdjacentBlock]);

  const goToChapter = useCallback(
    (direction: 1 | -1) => {
      const chapter = chapterIndexRef.current;
      const target = chapter + direction;
      if (target < 0 || target >= chaptersRef.current.length) {
        onToast?.(direction > 0 ? 'Last chapter' : 'First chapter');
        return;
      }
      seekToSentence(target, 0, statusRef.current === 'playing');
    },
    [onToast, seekToSentence]
  );

  const nextChapter = useCallback(() => goToChapter(1), [goToChapter]);
  const prevChapter = useCallback(() => goToChapter(-1), [goToChapter]);

  const speakTestSample = useCallback(
    (sample?: string) => {
      if (!isTtsSupported() || (ttsRef.current.engineId === BROWSER_ENGINE_ID && voicesRef.current.length === 0)) {
        void diagnoseTts().then((diag) => {
          setDiagnostics(diag);
          onToast?.(
            diag.supported
              ? 'Speech engine is still starting — try again in a moment'
              : 'No usable speech engine found — open TTS settings for details'
          );
        });
        return;
      }
      runIdRef.current += 1;
      stopSpeaking();
      void speakOnce(
        buildSpeakRequest(sample || `This is how ${book.title || 'your book'} will sound.`)
      );
    },
    [book.title, buildSpeakRequest, onToast]
  );

  /* ---------------------------------------------------------------- */
  /* Effects: chapter changes, live setting changes, cleanup           */
  /* ---------------------------------------------------------------- */

  useEffect(() => {
    const pending = pendingAdvanceRef.current;
    if (pending === null) {
      // Manual navigation while narration is running: follow the reader.
      if (statusRef.current === 'playing') {
        setActiveChapter(chapterIndex);
        startAt(chapterIndex, 0);
      }
      return;
    }
    if (pending.chapter !== chapterIndex) return;
    pendingAdvanceRef.current = null;
    if (statusRef.current !== 'playing') return;
    startAt(chapterIndex, pending.sentence);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [chapterIndex]);

  // A speed change must be audible right away, but tapping +/- five times in a
  // row must not restart the sentence five times: re-speak the current sentence
  // once the taps settle.
  const prevRateRef = useRef(tts.rate);
  const rateRestartTimerRef = useRef<number | null>(null);
  useEffect(() => {
    if (prevRateRef.current === tts.rate) return;
    prevRateRef.current = tts.rate;
    if (statusRef.current !== 'playing') return;
    if (rateRestartTimerRef.current !== null) {
      window.clearTimeout(rateRestartTimerRef.current);
    }
    rateRestartTimerRef.current = window.setTimeout(() => {
      rateRestartTimerRef.current = null;
      startAt(cursorRef.current.chapterIndex, cursorRef.current.sentenceIndex);
    }, 280);
  }, [tts.rate, startAt]);

  useEffect(() => {
    return () => {
      if (rateRestartTimerRef.current !== null) {
        window.clearTimeout(rateRestartTimerRef.current);
      }
    };
  }, []);

  // Notification / lock-screen buttons drive the same controls as the bubble.
  useEffect(() => {
    const remove = addNativeMediaActionListener((action) => {
      // Native already performed the action (it must work with the WebView
      // suspended), so JS only mirrors the state instead of acting again.
      if (action === 'play') {
        setStatus('playing');
      } else if (action === 'pause') {
        setStatus('paused');
      } else if (action === 'stop') {
        stop();
      }
      // 'next' / 'previous' need no work here: the native session emits
      // ttsSentence for the new position and the UI follows.
    });
    return remove;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [play, pause, resume, stop, nextChapter, prevChapter]);

  // Native session events: position, highlight, and chapter transitions.
  useEffect(() => {
    const remove = addNativeSessionListeners({
      onSentence: (index) => {
        const state = nativeRunRef.current;
        if (!state || state.runId !== runIdRef.current) return;
        const segments = segmentsForChapter(state.chapter);
        const absolute = state.startSentence + index;
        const sentence = segments.sentences[absolute];
        if (!sentence) return;

        cursorRef.current = { chapterIndex: state.chapter, sentenceIndex: absolute };
        setPosition({
          chapterIndex: state.chapter,
          blockIndex: sentence.blockIndex,
          sentenceIndex: sentence.sentenceIndex,
        });
        setSentenceText(sentence.text);
        applyHighlight(state.chapter, sentence.blockIndex, sentence.sentenceIndex, sentence.text);
        persistProgress(state.chapter, sentence.blockIndex, sentence.sentenceIndex);
        setProgressPercent(
          ((state.chapter + chapterFraction(segments, sentence.blockIndex)) /
            Math.max(1, chaptersRef.current.length)) *
            100
        );
      },
      onDone: (reason) => {
        const state = nativeRunRef.current;
        if (!state || state.runId !== runIdRef.current) return;
        nativeRunRef.current = null;

        if (sleepRef.current.mode === 'chapter-end') {
          setStatus('paused');
          onToast?.('Stopped at the end of the chapter');
          releaseWakeLock();
          return;
        }

        const nextChapter = state.chapter + 1;
        if (nextChapter >= chaptersRef.current.length) {
          setStatus('idle');
          setSentenceText('');
          clearTtsHighlight(containerRef.current);
          releaseWakeLock();
          onToast?.(reason === 'error' ? 'Narration stopped unexpectedly' : 'Finished the book');
          return;
        }

        pendingAdvanceRef.current = { chapter: nextChapter, sentence: 0 };
        setActiveChapter(nextChapter);
        setPosition({ chapterIndex: nextChapter, blockIndex: 0, sentenceIndex: 0 });
        onRequestChapter(nextChapter);
      },
    });
    return remove;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [applyHighlight, onRequestChapter, persistProgress, segmentsForChapter, setActiveChapter]);

  useEffect(() => {
    installInteractionTracking();
  }, []);

  useEffect(() => {
    void refreshDiagnostics();
  }, [refreshDiagnostics, book.id]);

  // Highlight toggles take effect immediately.
  useEffect(() => {
    if (!tts.highlightEnabled) clearTtsHighlight(containerRef.current);
  }, [tts.highlightEnabled, containerRef]);

  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    const session = navigator.mediaSession;
    const handlers: Array<[MediaSessionAction, MediaSessionActionHandler]> = [
      ['play', () => resume()],
      ['pause', () => pause()],
      ['stop', () => stop()],
      ['nexttrack', () => nextChapter()],
      ['previoustrack', () => prevChapter()],
      ['seekforward', () => nextParagraph()],
      ['seekbackward', () => prevParagraph()],
    ];
    for (const [action, handler] of handlers) {
      try {
        session.setActionHandler(action, handler);
      } catch {
        // Unsupported action on this platform.
      }
    }
    return () => {
      for (const [action] of handlers) {
        try {
          session.setActionHandler(action, null);
        } catch {
          // Ignore.
        }
      }
    };
  }, [nextChapter, nextParagraph, pause, prevChapter, prevParagraph, resume, stop]);

  useEffect(() => {
    return () => {
      runIdRef.current += 1;
      stopSpeaking();
      clearTtsHighlight(containerRef.current);
      releaseWakeLock();
    };
  }, [containerRef, releaseWakeLock]);

  // A new book must never resume the previous book's narration.
  useEffect(() => {
    runIdRef.current += 1;
    stopSpeaking();
    cursorRef.current = { chapterIndex: 0, sentenceIndex: 0 };
    pendingAdvanceRef.current = null;
    setStatus('idle');
    setSentenceText('');
    setProgressPercent(0);
    clearTtsHighlight(containerRef.current);
  }, [book.id, containerRef]);

  const setSpeed = useCallback(
    (rate: number) => {
      const clamped = Math.min(MAX_TTS_RATE, Math.max(MIN_TTS_RATE, Number(rate.toFixed(2))));
      onUpdateSpeed?.(clamped);
    },
    [onUpdateSpeed]
  );

  const setSavedProgress = useCallback((progress: TtsProgress | null) => {
    savedProgressRef.current = progress;
  }, []);

  const currentSentence = useMemo(() => {
    const segments = segmentsForChapter(position.chapterIndex);
    return (
      segments.sentences.find(
        (s) => s.blockIndex === position.blockIndex && s.sentenceIndex === position.sentenceIndex
      ) || null
    );
  }, [position.blockIndex, position.sentenceIndex, position.chapterIndex, segmentsForChapter]);

  const chapterTitle =
    chapters[position.chapterIndex]?.title || chapters[chapterIndex]?.title || '';

  // Follow-along works in both modes: scroll highlights + scrolls, paged highlights + turns pages.
  const canHighlight = true;

  return {
    status,
    isActive: status === 'playing' || status === 'paused',
    isPlaying: status === 'playing',
    isPaused: status === 'paused',
    errorMessage,
    position,
    sentenceText,
    currentSentence,
    chapterTitle,
    bookTitle: book.title,
    progressPercent,
    voices,
    voicesLoading,
    activeVoice,
    resolvedLanguage,
    sleep,
    speed: tts.rate,
    setSpeed,
    setSleepMode,
    canHighlight,
    refreshVoices,
    diagnostics,
    refreshDiagnostics,
    play,
    pause,
    resume,
    stop,
    toggle,
    nextParagraph,
    prevParagraph,
    nextChapter,
    prevChapter,
    seekToSentence,
    speakTestSample,
    cancelSleepTimer: () => setSleepMode('off'),
    setSavedProgress,
    flatIndexForPosition,
    segmentsForChapter,
  };
}

export type TtsNarrator = ReturnType<typeof useTtsNarrator>;
