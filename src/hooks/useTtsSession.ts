import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  BookRecord,
  ChapterData,
  ReaderSettings,
  TtsBookPreferences,
  TtsBookProgress,
  TtsResumeAfterCallPolicy,
  TtsSettings,
  TtsSleepTimerMode,
} from '../types/bookflow';
import {
  clearTtsBookPreferences,
  getTtsBookPreferences,
  getTtsProgress,
  saveTtsBookPreferences,
  saveTtsProgress,
} from '../utils/storageDb';
import {
  PreparedChapterTts,
  TtsCapabilities,
  TtsEngineDescriptor,
  TtsEngineStatus,
  TtsPauseReason,
  TtsSegment,
  TtsSleepTimerState,
  TtsVoiceDescriptor,
  computeSleepTimerRemainingMs,
  createSleepTimerState,
  persistSleepTimer,
  pickBestVoiceForLanguage,
  prepareChapterTtsData,
  readPersistedSleepTimer,
  resolveCallInterruptionTransition,
  resolveEffectiveTtsLanguage,
  splitSpeakableChunks,
  ttsBridge,
} from '../utils/ttsEngine';

export interface EffectiveTtsConfig {
  engineId: string;
  voiceUri: string;
  language: string;
  rate: number;
  pitch: number;
  usingBookOverride: boolean;
}

interface UseTtsSessionParams {
  book: BookRecord;
  chapters: ChapterData[];
  chapterIndex: number;
  processedChapterHtml: string;
  settings: ReaderSettings;
  onUpdateSettings: (next: ReaderSettings) => void;
  onNavigateToChapter: (targetChapterIndex: number, scrollRatio?: number) => void;
  onToast: (msg: string) => void;
  findVisibleStartSegmentId?: () => string | null;
  findVisibleStartText?: () => string | null;
}

export function isTtsPlaybackActiveStatus(status: TtsEngineStatus): boolean {
  return status === 'speaking' || status === 'paused' || status === 'interrupted';
}

export type TtsOptInRequest =
  | { kind: 'play'; fromVisible?: boolean; resumeSaved?: boolean }
  | { kind: 'selection'; text: string }
  | { kind: 'toggle' };

const PAUSE_IDLE_TIMEOUT_MS = 5 * 60_000;

export function useTtsSession({
  book,
  chapters,
  chapterIndex,
  processedChapterHtml,
  settings,
  onUpdateSettings,
  onNavigateToChapter,
  onToast,
  findVisibleStartSegmentId,
  findVisibleStartText,
}: UseTtsSessionParams) {
  const [capabilities, setCapabilities] = useState<TtsCapabilities>(() => ttsBridge.getCapabilities());
  const [engines, setEngines] = useState<TtsEngineDescriptor[]>([]);
  const [voices, setVoices] = useState<TtsVoiceDescriptor[]>([]);
  const [voicesLoaded, setVoicesLoaded] = useState(false);

  const [bookPrefs, setBookPrefs] = useState<TtsBookPreferences | null>(null);
  const [savedTtsProgress, setSavedTtsProgress] = useState<TtsBookProgress | null>(null);

  const [panelVisible, setPanelVisible] = useState(false);
  const [optInPrompt, setOptInPrompt] = useState<TtsOptInRequest | null>(null);
  const [status, setStatus] = useState<TtsEngineStatus>(() => {
    if (!settings.tts.enabled) return 'disabled';
    return ttsBridge.getCapabilities().available ? 'idle' : 'unavailable';
  });
  const [pauseReason, setPauseReason] = useState<TtsPauseReason>(() =>
    settings.tts.enabled ? 'none' : 'disabled'
  );
  const [activeSegmentIndex, setActiveSegmentIndex] = useState(0);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);

  const [sleepTimer, setSleepTimer] = useState<TtsSleepTimerState>(() =>
    readPersistedSleepTimer(book.id)
  );
  const [sleepRemainingMs, setSleepRemainingMs] = useState<number>(() =>
    computeSleepTimerRemainingMs(readPersistedSleepTimer(book.id))
  );

  // Refs for authoritative async queue control (eliminates stale closures & overlapping queues)
  const generationRef = useRef(0);
  const statusRef = useRef<TtsEngineStatus>(status);
  statusRef.current = status;
  const activeSegmentIndexRef = useRef(activeSegmentIndex);
  activeSegmentIndexRef.current = activeSegmentIndex;
  const chapterIndexRef = useRef(chapterIndex);
  chapterIndexRef.current = chapterIndex;
  const chaptersRef = useRef<ChapterData[]>(chapters);
  chaptersRef.current = chapters;

  const wasPlayingBeforeCallRef = useRef(false);
  const hasAudioFocusRef = useRef(true);
  const hasActiveSessionRef = useRef(false);
  const ttsSettingsRef = useRef(settings.tts);
  ttsSettingsRef.current = settings.tts;
  const pendingStartRef = useRef<{
    targetChapterIndex: number;
    targetSegmentIndex: number;
    autoplay: boolean;
  } | null>(null);

  const processedChapterHtmlRef = useRef(processedChapterHtml);
  processedChapterHtmlRef.current = processedChapterHtml;
  const onDemandPreparedRef = useRef<{
    html: string;
    chapterIndex: number;
    result: PreparedChapterTts;
  } | null>(null);

  const shouldPrepareChapter =
    settings.tts.enabled &&
    (panelVisible || isTtsPlaybackActiveStatus(status) || Boolean(pendingStartRef.current));

  // Prepare deterministic TTS segment map ONLY when TTS is enabled and active/visible
  const preparedChapter: PreparedChapterTts = useMemo(() => {
    if (!shouldPrepareChapter) {
      return {
        segments: [],
        markedHtml: processedChapterHtml,
        granularity: 'sentence',
      };
    }
    const cached = onDemandPreparedRef.current;
    if (cached && cached.html === processedChapterHtml && cached.chapterIndex === chapterIndex) {
      return cached.result;
    }
    const result = prepareChapterTtsData(processedChapterHtml, chapterIndex);
    onDemandPreparedRef.current = { html: processedChapterHtml, chapterIndex, result };
    return result;
  }, [shouldPrepareChapter, processedChapterHtml, chapterIndex]);

  const segments = preparedChapter.segments;
  const segmentsRef = useRef<TtsSegment[]>(segments);
  segmentsRef.current = segments;

  const prepareOnDemand = useCallback((): PreparedChapterTts => {
    const html = processedChapterHtmlRef.current;
    const chIdx = chapterIndexRef.current;
    const cached = onDemandPreparedRef.current;
    if (cached && cached.html === html && cached.chapterIndex === chIdx) {
      segmentsRef.current = cached.result.segments;
      return cached.result;
    }
    const result = prepareChapterTtsData(html, chIdx);
    onDemandPreparedRef.current = { html, chapterIndex: chIdx, result };
    segmentsRef.current = result.segments;
    return result;
  }, []);

  const effectiveConfig: EffectiveTtsConfig = useMemo(() => {
    const useOverride = Boolean(settings.tts.usePerBookOverrides && bookPrefs?.useBookOverride);
    return {
      engineId: (useOverride && bookPrefs?.engineId) || settings.tts.engineId,
      voiceUri:
        useOverride && typeof bookPrefs?.voiceUri === 'string'
          ? bookPrefs.voiceUri
          : settings.tts.voiceUri,
      language: (useOverride && bookPrefs?.language) || settings.tts.language,
      rate:
        useOverride && typeof bookPrefs?.rate === 'number'
          ? bookPrefs.rate
          : settings.tts.rate,
      pitch:
        useOverride && typeof bookPrefs?.pitch === 'number'
          ? bookPrefs.pitch
          : settings.tts.pitch,
      usingBookOverride: useOverride,
    };
  }, [settings.tts, bookPrefs]);

  const effectiveConfigRef = useRef(effectiveConfig);
  effectiveConfigRef.current = effectiveConfig;

  const resolvedLang = useMemo(
    () => resolveEffectiveTtsLanguage(effectiveConfig.language, book.language),
    [effectiveConfig.language, book.language]
  );

  const voiceSelection = useMemo(
    () => pickBestVoiceForLanguage(voices, resolvedLang.effectiveLang, effectiveConfig.voiceUri),
    [voices, resolvedLang.effectiveLang, effectiveConfig.voiceUri]
  );
  const voiceSelectionRef = useRef(voiceSelection);
  voiceSelectionRef.current = voiceSelection;

  // Load engines & voices ONLY on explicit user action when TTS is enabled
  const refreshVoices = useCallback(async (engineId?: string) => {
    if (!ttsSettingsRef.current.enabled) {
      return;
    }
    const caps = ttsBridge.getCapabilities();
    setCapabilities(caps);
    if (!caps.available) {
      setStatus('unavailable');
      setStatusNotice(caps.reason || 'TTS is unavailable on this device.');
      setVoicesLoaded(true);
      return;
    }
    try {
      const [engList, voiceList] = await Promise.all([
        ttsBridge.listEngines(),
        ttsBridge.listVoices(engineId),
      ]);
      setEngines(engList);
      setVoices(voiceList);
      setVoicesLoaded(true);
      if (voiceList.length === 0 && caps.platform === 'android-native') {
        setStatusNotice('No voices found for the selected speech engine. Check device TTS voice data.');
      }
    } catch {
      setVoicesLoaded(true);
    }
  }, []);

  // Load per-book preferences & TTS progress whenever book switches (without initializing TTS engine)
  useEffect(() => {
    let cancelled = false;
    generationRef.current += 1;
    if (hasActiveSessionRef.current) {
      hasActiveSessionRef.current = false;
      void ttsBridge.stop(true);
    }
    setPanelVisible(false);
    setOptInPrompt(null);
    setStatus(
      !ttsSettingsRef.current.enabled
        ? 'disabled'
        : ttsBridge.getCapabilities().available
          ? 'idle'
          : 'unavailable'
    );
    setPauseReason(ttsSettingsRef.current.enabled ? 'none' : 'disabled');
    setActiveSegmentIndex(0);
    setStatusNotice(null);
    wasPlayingBeforeCallRef.current = false;

    const timer = readPersistedSleepTimer(book.id);
    setSleepTimer(timer);
    setSleepRemainingMs(computeSleepTimerRemainingMs(timer));

    (async () => {
      const [prefs, prog] = await Promise.all([
        getTtsBookPreferences(book.id),
        getTtsProgress(book.id),
      ]);
      if (cancelled) return;
      setBookPrefs(prefs);
      setSavedTtsProgress(prog);

      // Inform user gracefully if saved voice is no longer installed (only when voices were loaded)
      if (prefs?.useBookOverride && prefs.voiceUri && voicesLoaded && voices.length > 0) {
        const exists = voices.some((v) => v.id === prefs.voiceUri);
        if (!exists) {
          setStatusNotice('Saved voice for this book is unavailable; using closest matching voice.');
        }
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [book.id]);

  // Cleanup on unmount only if an active session existed
  useEffect(() => {
    return () => {
      generationRef.current += 1;
      if (hasActiveSessionRef.current) {
        hasActiveSessionRef.current = false;
        void ttsBridge.stop(true);
      }
    };
  }, []);

  const persistCurrentTtsPosition = useCallback(
    (chIdx: number, segIdx: number, segList: TtsSegment[]) => {
      const seg = segList[segIdx];
      const ch = chaptersRef.current[chIdx];
      if (!seg || !ch) return;
      const prog: TtsBookProgress = {
        bookId: book.id,
        chapterIndex: chIdx,
        segmentIndex: segIdx,
        segmentId: seg.id,
        chapterHref: ch.href,
        snippet: seg.text.slice(0, 120),
        updatedAt: Date.now(),
      };
      setSavedTtsProgress(prog);
      void saveTtsProgress(prog);
    },
    [book.id]
  );

  // Helper to update global or per-book TTS configuration cleanly
  const updateEffectiveSetting = useCallback(
    (patch: Partial<Pick<TtsSettings, 'engineId' | 'voiceUri' | 'language' | 'rate' | 'pitch'>>) => {
      if (settings.tts.usePerBookOverrides) {
        const nextPrefs: TtsBookPreferences = {
          bookId: book.id,
          useBookOverride: true,
          engineId: patch.engineId ?? effectiveConfigRef.current.engineId,
          voiceUri: patch.voiceUri !== undefined ? patch.voiceUri : effectiveConfigRef.current.voiceUri,
          language: patch.language ?? effectiveConfigRef.current.language,
          rate: patch.rate ?? effectiveConfigRef.current.rate,
          pitch: patch.pitch ?? effectiveConfigRef.current.pitch,
          updatedAt: Date.now(),
        };
        setBookPrefs(nextPrefs);
        void saveTtsBookPreferences(nextPrefs);
      } else {
        onUpdateSettings({
          ...settings,
          tts: {
            ...settings.tts,
            ...patch,
          },
        });
      }
    },
    [book.id, onUpdateSettings, settings]
  );

  const toggleBookOverride = useCallback(
    (useBookOverride: boolean) => {
      if (!useBookOverride) {
        const nextPrefs: TtsBookPreferences = {
          bookId: book.id,
          useBookOverride: false,
          updatedAt: Date.now(),
        };
        setBookPrefs(nextPrefs);
        void saveTtsBookPreferences(nextPrefs);
        return;
      }
      const nextPrefs: TtsBookPreferences = {
        bookId: book.id,
        useBookOverride: true,
        engineId: effectiveConfigRef.current.engineId,
        voiceUri: effectiveConfigRef.current.voiceUri,
        language: effectiveConfigRef.current.language,
        rate: effectiveConfigRef.current.rate,
        pitch: effectiveConfigRef.current.pitch,
        updatedAt: Date.now(),
      };
      setBookPrefs(nextPrefs);
      void saveTtsBookPreferences(nextPrefs);
    },
    [book.id]
  );

  const resetBookPreferencesToDefaults = useCallback(async () => {
    setBookPrefs(null);
    await clearTtsBookPreferences(book.id);
    onToast('Using general TTS defaults for this book');
  }, [book.id, onToast]);

  const stopTts = useCallback(
    async (reason: TtsPauseReason = 'user') => {
      generationRef.current += 1;
      wasPlayingBeforeCallRef.current = false;
      pendingStartRef.current = null;
      if (hasActiveSessionRef.current) {
        hasActiveSessionRef.current = false;
        await ttsBridge.stop(true);
      }
      const nextStatus: TtsEngineStatus = !ttsSettingsRef.current.enabled
        ? 'disabled'
        : !capabilities.available
          ? 'unavailable'
          : reason === 'idle_timeout'
            ? 'idle'
            : 'stopped';
      setStatus(nextStatus);
      setPauseReason(ttsSettingsRef.current.enabled ? reason : 'disabled');
      setPanelVisible(false);
      // Do not keep sleep timer dangling after explicit stop
      const cleared = createSleepTimerState(book.id, 'off', 0);
      setSleepTimer(cleared);
      setSleepRemainingMs(0);
      persistSleepTimer(cleared);
    },
    [book.id, capabilities.available]
  );

  // Enforce master toggle OFF immediately: stop playback, clear notification & hide controls while preserving preferences
  useEffect(() => {
    if (!settings.tts.enabled) {
      generationRef.current += 1;
      wasPlayingBeforeCallRef.current = false;
      pendingStartRef.current = null;
      if (hasActiveSessionRef.current) {
        hasActiveSessionRef.current = false;
        void ttsBridge.stop(true);
      }
      setPanelVisible(false);
      setStatus('disabled');
      setPauseReason('disabled');
      setStatusNotice(null);
    } else if (statusRef.current === 'disabled') {
      setStatus(ttsBridge.getCapabilities().available ? 'idle' : 'unavailable');
      setPauseReason('none');
      setStatusNotice(null);
    }
  }, [settings.tts.enabled]);

  // Sync live notification/lock-screen/background toggles ONLY when an active session is already running
  useEffect(() => {
    if (!settings.tts.enabled || !hasActiveSessionRef.current) return;
    void ttsBridge.syncPolicy({
      ttsEnabled: settings.tts.enabled,
      showNotification: settings.tts.showNotification,
      lockScreenControls: settings.tts.lockScreenControls,
      allowBackgroundPlayback: settings.tts.allowBackgroundPlayback,
    });
  }, [
    settings.tts.enabled,
    settings.tts.showNotification,
    settings.tts.lockScreenControls,
    settings.tts.allowBackgroundPlayback,
  ]);

  // Auto-expire paused/interrupted sessions after 5 minutes of idle so notifications never linger indefinitely
  useEffect(() => {
    if (!hasActiveSessionRef.current) return;
    if (status !== 'paused' && status !== 'interrupted') return;
    const timer = window.setTimeout(() => {
      if (statusRef.current === 'paused' || statusRef.current === 'interrupted') {
        void stopTts('idle_timeout');
      }
    }, PAUSE_IDLE_TIMEOUT_MS);
    return () => window.clearTimeout(timer);
  }, [status, stopTts]);

  const pauseTts = useCallback(
    async (reason: TtsPauseReason = 'user') => {
      generationRef.current += 1;
      if (reason === 'user') {
        wasPlayingBeforeCallRef.current = false;
      }
      await ttsBridge.pause();
      setStatus(reason === 'call' ? 'interrupted' : 'paused');
      setPauseReason(reason);
      persistCurrentTtsPosition(
        chapterIndexRef.current,
        activeSegmentIndexRef.current,
        segmentsRef.current
      );
      const ch = chaptersRef.current[chapterIndexRef.current];
      const segCount = Math.max(1, segmentsRef.current.length);
      const policy = ttsSettingsRef.current;
      await ttsBridge.updateNowPlaying({
        bookId: book.id,
        bookTitle: book.title,
        chapterTitle: ch?.title || '',
        segmentLabel: `${activeSegmentIndexRef.current + 1} / ${segCount}`,
        progressPercent: Math.round(((activeSegmentIndexRef.current + 1) / segCount) * 100),
        isPlaying: false,
        ttsEnabled: policy.enabled,
        showNotification: policy.showNotification,
        lockScreenControls: policy.lockScreenControls,
        allowBackgroundPlayback: policy.allowBackgroundPlayback,
      });
    },
    [book.id, book.title, persistCurrentTtsPosition]
  );

  // Core speak driver for a specific segment & chunk queue inside current chapter
  const speakSegmentAt = useCallback(
    async (segIndex: number) => {
      if (!ttsSettingsRef.current.enabled) {
        setStatus('disabled');
        setPauseReason('disabled');
        return;
      }
      if (!ttsBridge.getCapabilities().available) {
        setStatus('unavailable');
        setStatusNotice('Speech synthesis is unavailable in this environment.');
        onToast('TTS unavailable');
        return;
      }

      const list = segmentsRef.current;
      const curChIdx = chapterIndexRef.current;

      // Empty or image-only chapter handling: safely skip to next readable chapter in spine
      if (list.length === 0 || segIndex >= list.length) {
        if (sleepTimer.mode === 'end-of-chapter' && segIndex >= list.length && list.length > 0) {
          const cleared = createSleepTimerState(book.id, 'off', 0);
          setSleepTimer(cleared);
          setSleepRemainingMs(0);
          persistSleepTimer(cleared);
          await pauseTts('sleep_timer');
          onToast('Sleep timer paused at end of chapter');
          return;
        }

        const nextReadableIdx = (() => {
          for (let i = curChIdx + 1; i < chaptersRef.current.length; i++) {
            if (chaptersRef.current[i].plainText.trim().length > 0) return i;
          }
          return -1;
        })();

        if (nextReadableIdx !== -1) {
          pendingStartRef.current = {
            targetChapterIndex: nextReadableIdx,
            targetSegmentIndex: 0,
            autoplay: true,
          };
          onNavigateToChapter(nextReadableIdx, 0);
        } else {
          await stopTts('end_of_book');
          onToast('Reached end of book');
        }
        return;
      }

      const clampedIdx = Math.max(0, Math.min(list.length - 1, segIndex));
      const seg = list[clampedIdx];
      const gen = ++generationRef.current;
      const cfg = effectiveConfigRef.current;
      const policy = ttsSettingsRef.current;
      const lang = resolveEffectiveTtsLanguage(cfg.language, book.language).effectiveLang;
      const pickedVoice = voiceSelectionRef.current.voice;

      hasActiveSessionRef.current = true;
      setActiveSegmentIndex(clampedIdx);
      setStatus('speaking');
      setPauseReason('none');
      setStatusNotice(null);
      setPanelVisible(true);
      persistCurrentTtsPosition(curChIdx, clampedIdx, list);

      const curChapter = chaptersRef.current[curChIdx];
      const pct = Math.round(((clampedIdx + 1) / Math.max(1, list.length)) * 100);
      void ttsBridge.updateNowPlaying({
        bookId: book.id,
        bookTitle: book.title,
        chapterTitle: curChapter?.title || `Chapter ${curChIdx + 1}`,
        segmentLabel: `${clampedIdx + 1} / ${list.length}`,
        progressPercent: pct,
        isPlaying: true,
        ttsEnabled: policy.enabled,
        showNotification: policy.showNotification,
        lockScreenControls: policy.lockScreenControls,
        allowBackgroundPlayback: policy.allowBackgroundPlayback,
      });

      const chunks = splitSpeakableChunks(seg.text, 360);
      if (chunks.length === 0) {
        if (generationRef.current === gen) {
          void speakSegmentAt(clampedIdx + 1);
        }
        return;
      }

      const speakChunkIdx = async (chunkIdx: number): Promise<void> => {
        if (generationRef.current !== gen || !ttsSettingsRef.current.enabled) return;
        if (chunkIdx >= chunks.length) {
          void speakSegmentAt(clampedIdx + 1);
          return;
        }
        const utteranceId = `bf_utt_${gen}_${clampedIdx}_${chunkIdx}`;
        const latestPolicy = ttsSettingsRef.current;
        await ttsBridge.speakUtterance({
          utteranceId,
          text: chunks[chunkIdx],
          engineId: cfg.engineId,
          voiceId: pickedVoice?.id || '',
          language: lang,
          rate: cfg.rate,
          pitch: cfg.pitch,
          bookId: book.id,
          bookTitle: book.title,
          chapterTitle: curChapter?.title || `Chapter ${curChIdx + 1}`,
          progressPercent: pct,
          resumeAfterCallPolicy: latestPolicy.resumeAfterCallPolicy as TtsResumeAfterCallPolicy,
          ttsEnabled: latestPolicy.enabled,
          showNotification: latestPolicy.showNotification,
          lockScreenControls: latestPolicy.lockScreenControls,
          allowBackgroundPlayback: latestPolicy.allowBackgroundPlayback,
          isPreview: false,
          onDone: () => {
            if (generationRef.current !== gen) return;
            void speakChunkIdx(chunkIdx + 1);
          },
          onError: (err) => {
            if (generationRef.current !== gen) return;
            setStatus('paused');
            setPauseReason('error');
            setStatusNotice(err);
          },
        });
      };

      await speakChunkIdx(0);
    },
    [
      book.id,
      book.language,
      book.title,
      onNavigateToChapter,
      onToast,
      pauseTts,
      persistCurrentTtsPosition,
      sleepTimer.mode,
      stopTts,
    ]
  );

  // Trigger pending cross-chapter autoplay once new chapter segments settle
  useEffect(() => {
    const pending = pendingStartRef.current;
    if (!pending || pending.targetChapterIndex !== chapterIndex || !shouldPrepareChapter) return;
    pendingStartRef.current = null;

    if (segments.length === 0) {
      if (pending.autoplay) {
        void speakSegmentAt(0); // Will auto-skip empty chapter to next readable one
      }
      return;
    }

    const clamped = Math.min(Math.max(0, pending.targetSegmentIndex), segments.length - 1);
    setActiveSegmentIndex(clamped);
    if (pending.autoplay) {
      void speakSegmentAt(clamped);
    }
  }, [chapterIndex, segments, shouldPrepareChapter, speakSegmentAt]);

  const startOrResumeTts = useCallback(
    async (opts?: { fromVisible?: boolean; resumeSaved?: boolean }) => {
      if (!ttsSettingsRef.current.enabled) {
        setOptInPrompt({
          kind: 'play',
          fromVisible: opts?.fromVisible,
          resumeSaved: opts?.resumeSaved,
        });
        return;
      }
      if (!ttsBridge.getCapabilities().available) {
        setPanelVisible(true);
        setStatus('unavailable');
        setStatusNotice('Speech synthesis is unavailable in this browser.');
        return;
      }

      setPanelVisible(true);
      if (segmentsRef.current.length === 0) {
        prepareOnDemand();
      }

      if (statusRef.current === 'paused' || statusRef.current === 'interrupted') {
        await speakSegmentAt(activeSegmentIndexRef.current);
        return;
      }

      if (opts?.resumeSaved && savedTtsProgress && savedTtsProgress.bookId === book.id) {
        const targetCh = Math.min(Math.max(0, savedTtsProgress.chapterIndex), Math.max(0, chapters.length - 1));
        if (targetCh !== chapterIndexRef.current) {
          pendingStartRef.current = {
            targetChapterIndex: targetCh,
            targetSegmentIndex: savedTtsProgress.segmentIndex,
            autoplay: true,
          };
          onNavigateToChapter(targetCh, 0);
          return;
        }
        const byId = segmentsRef.current.findIndex((s) => s.id === savedTtsProgress.segmentId);
        const startIdx = byId >= 0 ? byId : savedTtsProgress.segmentIndex;
        await speakSegmentAt(startIdx);
        return;
      }

      let startSegIdx = 0;
      if (opts?.fromVisible) {
        const visibleId = findVisibleStartSegmentId?.();
        if (visibleId) {
          const foundIdx = segmentsRef.current.findIndex((s) => s.id === visibleId);
          if (foundIdx >= 0) startSegIdx = foundIdx;
        } else {
          const visibleText = findVisibleStartText?.()?.replace(/\s+/g, ' ').trim().toLowerCase() || '';
          if (visibleText) {
            const prefix = visibleText.slice(0, Math.min(36, visibleText.length));
            const foundIdx = segmentsRef.current.findIndex((seg) => {
              const segNorm = seg.text.replace(/\s+/g, ' ').trim().toLowerCase();
              return segNorm.includes(prefix) || visibleText.includes(segNorm.slice(0, Math.min(28, segNorm.length)));
            });
            if (foundIdx >= 0) startSegIdx = foundIdx;
          }
        }
      }

      if (segmentsRef.current.length === 0) {
        // Find next readable chapter automatically if current is Cover or image-only
        const nextReadable = chapters.findIndex(
          (ch, idx) => idx >= chapterIndexRef.current && ch.plainText.trim().length > 0
        );
        if (nextReadable > chapterIndexRef.current) {
          pendingStartRef.current = {
            targetChapterIndex: nextReadable,
            targetSegmentIndex: 0,
            autoplay: true,
          };
          onNavigateToChapter(nextReadable, 0);
          return;
        }
        setStatusNotice('No readable text found in this chapter.');
        onToast('Nothing readable in this chapter to speak');
        return;
      }

      await speakSegmentAt(startSegIdx);
    },
    [
      book.id,
      chapters,
      findVisibleStartSegmentId,
      findVisibleStartText,
      onNavigateToChapter,
      onToast,
      prepareOnDemand,
      savedTtsProgress,
      speakSegmentAt,
    ]
  );

  const startFromSelectedText = useCallback(
    async (selectedText: string) => {
      if (!ttsSettingsRef.current.enabled) {
        setOptInPrompt({ kind: 'selection', text: selectedText });
        return;
      }
      if (!ttsBridge.getCapabilities().available) {
        setPanelVisible(true);
        setStatus('unavailable');
        setStatusNotice('Speech synthesis is unavailable in this browser.');
        return;
      }
      const norm = selectedText.replace(/\s+/g, ' ').trim().toLowerCase();
      setPanelVisible(true);
      if (segmentsRef.current.length === 0) {
        prepareOnDemand();
      }
      if (norm && segmentsRef.current.length > 0) {
        const prefix = norm.slice(0, Math.min(36, norm.length));
        const matchIdx = segmentsRef.current.findIndex((seg) => {
          const segNorm = seg.text.replace(/\s+/g, ' ').trim().toLowerCase();
          return segNorm.includes(prefix) || norm.includes(segNorm.slice(0, Math.min(28, segNorm.length)));
        });
        if (matchIdx >= 0) {
          await speakSegmentAt(matchIdx);
          return;
        }
      }
      await startOrResumeTts({ fromVisible: true });
    },
    [prepareOnDemand, speakSegmentAt, startOrResumeTts]
  );

  const togglePlayPause = useCallback(async () => {
    if (!ttsSettingsRef.current.enabled) {
      setOptInPrompt({ kind: 'toggle' });
      return;
    }
    if (statusRef.current === 'speaking') {
      await pauseTts('user');
    } else {
      await startOrResumeTts({
        fromVisible: statusRef.current === 'idle' || statusRef.current === 'stopped',
      });
    }
  }, [pauseTts, startOrResumeTts]);

  const requestTtsAction = useCallback(
    (req: TtsOptInRequest) => {
      if (!ttsSettingsRef.current.enabled) {
        setOptInPrompt(req);
        return;
      }
      if (req.kind === 'selection') {
        void startFromSelectedText(req.text);
      } else if (req.kind === 'toggle') {
        void togglePlayPause();
      } else {
        void startOrResumeTts({ fromVisible: req.fromVisible, resumeSaved: req.resumeSaved });
      }
    },
    [startFromSelectedText, startOrResumeTts, togglePlayPause]
  );

  const dismissOptInPrompt = useCallback(() => {
    setOptInPrompt(null);
  }, []);

  const confirmEnableTts = useCallback(() => {
    setOptInPrompt(null);
    onUpdateSettings({
      ...settings,
      tts: {
        ...settings.tts,
        enabled: true,
      },
    });
    setStatus(ttsBridge.getCapabilities().available ? 'idle' : 'unavailable');
    setPauseReason('none');
    setPanelVisible(true);
    onToast('Text-to-Speech enabled — tap Play when ready');
  }, [onToast, onUpdateSettings, settings]);

  const nextParagraph = useCallback(async () => {
    const list = segmentsRef.current;
    const curSeg = list[activeSegmentIndexRef.current];
    if (!curSeg) {
      await speakSegmentAt(list.length);
      return;
    }
    const nextIdx = list.findIndex(
      (s, i) => i > activeSegmentIndexRef.current && s.paragraphIndex > curSeg.paragraphIndex
    );
    if (nextIdx >= 0) {
      if (statusRef.current === 'speaking') {
        await speakSegmentAt(nextIdx);
      } else {
        setActiveSegmentIndex(nextIdx);
        persistCurrentTtsPosition(chapterIndexRef.current, nextIdx, list);
      }
    } else {
      // Advance to next chapter
      const nextCh = chapterIndexRef.current + 1;
      if (nextCh < chaptersRef.current.length) {
        pendingStartRef.current = {
          targetChapterIndex: nextCh,
          targetSegmentIndex: 0,
          autoplay: statusRef.current === 'speaking',
        };
        onNavigateToChapter(nextCh, 0);
      }
    }
  }, [onNavigateToChapter, persistCurrentTtsPosition, speakSegmentAt]);

  const prevParagraph = useCallback(async () => {
    const list = segmentsRef.current;
    const curSeg = list[activeSegmentIndexRef.current];
    if (!curSeg) return;

    // Find start of previous paragraph (or start of current if mid-paragraph)
    let targetPara = curSeg.paragraphIndex;
    if (curSeg.sentenceIndex === 0) {
      targetPara = Math.max(0, curSeg.paragraphIndex - 1);
    }

    if (curSeg.paragraphIndex === 0 && curSeg.sentenceIndex === 0 && chapterIndexRef.current > 0) {
      const prevCh = chapterIndexRef.current - 1;
      pendingStartRef.current = {
        targetChapterIndex: prevCh,
        targetSegmentIndex: 0,
        autoplay: statusRef.current === 'speaking',
      };
      onNavigateToChapter(prevCh, 0);
      return;
    }

    const targetIdx = list.findIndex((s) => s.paragraphIndex === targetPara);
    const resolvedIdx = targetIdx >= 0 ? targetIdx : 0;
    if (statusRef.current === 'speaking') {
      await speakSegmentAt(resolvedIdx);
    } else {
      setActiveSegmentIndex(resolvedIdx);
      persistCurrentTtsPosition(chapterIndexRef.current, resolvedIdx, list);
    }
  }, [onNavigateToChapter, persistCurrentTtsPosition, speakSegmentAt]);

  const nextChapterTts = useCallback(async () => {
    const nextCh = chapterIndexRef.current + 1;
    if (nextCh >= chaptersRef.current.length) return;
    pendingStartRef.current = {
      targetChapterIndex: nextCh,
      targetSegmentIndex: 0,
      autoplay: statusRef.current === 'speaking',
    };
    onNavigateToChapter(nextCh, 0);
  }, [onNavigateToChapter]);

  const prevChapterTts = useCallback(async () => {
    const prevCh = chapterIndexRef.current - 1;
    if (prevCh < 0) return;
    pendingStartRef.current = {
      targetChapterIndex: prevCh,
      targetSegmentIndex: 0,
      autoplay: statusRef.current === 'speaking',
    };
    onNavigateToChapter(prevCh, 0);
  }, [onNavigateToChapter]);

  const setLiveRate = useCallback(
    (nextRate: number) => {
      const clamped = Number(Math.min(2.5, Math.max(0.5, nextRate)).toFixed(2));
      updateEffectiveSetting({ rate: clamped });
      void ttsBridge.setRate(clamped);
      if (statusRef.current === 'speaking') {
        void speakSegmentAt(activeSegmentIndexRef.current);
      }
    },
    [speakSegmentAt, updateEffectiveSetting]
  );

  const setLivePitch = useCallback(
    (nextPitch: number) => {
      const clamped = Number(Math.min(2.0, Math.max(0.5, nextPitch)).toFixed(2));
      updateEffectiveSetting({ pitch: clamped });
      void ttsBridge.setPitch(clamped);
      if (statusRef.current === 'speaking') {
        void speakSegmentAt(activeSegmentIndexRef.current);
      }
    },
    [speakSegmentAt, updateEffectiveSetting]
  );

  const setVoiceAndRestartIfSpeaking = useCallback(
    (voiceId: string) => {
      updateEffectiveSetting({ voiceUri: voiceId });
      if (statusRef.current === 'speaking') {
        window.setTimeout(() => void speakSegmentAt(activeSegmentIndexRef.current), 40);
      }
    },
    [speakSegmentAt, updateEffectiveSetting]
  );

  const setLanguageAndRestartIfSpeaking = useCallback(
    (language: string) => {
      updateEffectiveSetting({ language, voiceUri: '' });
      if (statusRef.current === 'speaking') {
        window.setTimeout(() => void speakSegmentAt(activeSegmentIndexRef.current), 40);
      }
    },
    [speakSegmentAt, updateEffectiveSetting]
  );

  const testVoice = useCallback(
    async (voiceId?: string) => {
      if (!ttsSettingsRef.current.enabled) {
        onToast('Enable Text-to-Speech first to preview voices.');
        return;
      }
      if (!ttsBridge.getCapabilities().available) {
        onToast('Speech synthesis unavailable');
        return;
      }
      const cfg = effectiveConfigRef.current;
      const lang = resolveEffectiveTtsLanguage(cfg.language, book.language).effectiveLang;
      const picked =
        voiceId || voiceSelectionRef.current.voice?.id || cfg.voiceUri;
      generationRef.current += 1;
      await ttsBridge.speakUtterance({
        utteranceId: `bf_test_${Date.now()}`,
        text: `BookFlow voice preview for ${book.title}. Comfortable narration for extended reading.`,
        engineId: cfg.engineId,
        voiceId: picked || '',
        language: lang,
        rate: cfg.rate,
        pitch: cfg.pitch,
        bookId: book.id,
        bookTitle: book.title,
        chapterTitle: 'Voice Test',
        progressPercent: 0,
        resumeAfterCallPolicy: settings.tts.resumeAfterCallPolicy,
        ttsEnabled: true,
        showNotification: false,
        lockScreenControls: false,
        allowBackgroundPlayback: false,
        isPreview: true,
        onError: (err) => {
          setStatusNotice(err);
          onToast(err);
        },
      });
    },
    [book.id, book.language, book.title, onToast, settings.tts.resumeAfterCallPolicy]
  );

  // Persistent Sleep Timer management
  const configureSleepTimer = useCallback(
    (mode: TtsSleepTimerMode, durationMinutes = 0) => {
      const next = createSleepTimerState(book.id, mode, durationMinutes);
      setSleepTimer(next);
      setSleepRemainingMs(computeSleepTimerRemainingMs(next));
      persistSleepTimer(next);
      if (mode === 'off') onToast('Sleep timer cancelled');
      else if (mode === 'end-of-chapter') onToast('Sleep timer: stop at end of chapter');
      else onToast(`Sleep timer set for ${durationMinutes} minutes`);
    },
    [book.id, onToast]
  );

  useEffect(() => {
    if (sleepTimer.mode !== 'duration' || !sleepTimer.endsAtEpochMs) {
      setSleepRemainingMs(0);
      return;
    }

    const checkExpiry = () => {
      const rem = computeSleepTimerRemainingMs(sleepTimer);
      setSleepRemainingMs(rem);
      if (rem <= 0) {
        const cleared = createSleepTimerState(book.id, 'off', 0);
        setSleepTimer(cleared);
        persistSleepTimer(cleared);
        if (statusRef.current === 'speaking') {
          void pauseTts('sleep_timer');
          onToast('Sleep timer expired — narration paused');
        }
      }
    };

    checkExpiry();
    const id = window.setInterval(checkExpiry, 1000);
    const onVisibility = () => {
      if (document.visibilityState === 'visible') checkExpiry();
    };
    document.addEventListener('visibilitychange', onVisibility);
    return () => {
      window.clearInterval(id);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, [book.id, onToast, pauseTts, sleepTimer]);

  // Native Android Service, MediaSession, Notification, Widget & Call-Interruption Sync
  useEffect(() => {
    return ttsBridge.subscribeNativeEvents((event) => {
      if (event.bookId && event.bookId !== book.id) {
        return; // Validate against active book identity
      }
      if (event.type === 'voicesChanged') {
        if (ttsSettingsRef.current.enabled) {
          void refreshVoices(effectiveConfigRef.current.engineId);
        }
        return;
      }
      if (!ttsSettingsRef.current.enabled) {
        return;
      }
      if (event.type === 'actionPause') {
        void pauseTts('user');
        return;
      }
      if (event.type === 'actionPlay') {
        void startOrResumeTts({ fromVisible: false });
        return;
      }
      if (event.type === 'actionStop') {
        void stopTts('user');
        return;
      }
      if (event.type === 'actionNext') {
        void nextParagraph();
        return;
      }
      if (event.type === 'actionPrev') {
        void prevParagraph();
        return;
      }
      if (event.type === 'callInterrupted' || event.type === 'audioFocusLost') {
        const decision = resolveCallInterruptionTransition({
          event: 'call_started',
          currentStatus: statusRef.current,
          wasPlayingBeforeInterruption: wasPlayingBeforeCallRef.current,
          resumePolicy: settings.tts.resumeAfterCallPolicy,
          hasAudioFocus: event.type !== 'audioFocusLost',
          sessionValid: true,
        });
        wasPlayingBeforeCallRef.current = decision.wasPlayingBeforeCall;
        if (event.type === 'audioFocusLost') hasAudioFocusRef.current = false;
        if (statusRef.current === 'speaking') {
          void pauseTts(event.type === 'callInterrupted' ? 'call' : 'audio_focus');
          setStatusNotice(
            event.type === 'callInterrupted'
              ? 'Paused during phone call.'
              : 'Paused for another audio app.'
          );
        }
        return;
      }
      if (event.type === 'callEnded' || event.type === 'audioFocusGained') {
        if (event.type === 'audioFocusGained') hasAudioFocusRef.current = true;
        const decision = resolveCallInterruptionTransition({
          event: 'call_ended',
          currentStatus: statusRef.current,
          wasPlayingBeforeInterruption: wasPlayingBeforeCallRef.current,
          resumePolicy: settings.tts.resumeAfterCallPolicy,
          hasAudioFocus: hasAudioFocusRef.current,
          sessionValid: true,
        });
        wasPlayingBeforeCallRef.current = decision.wasPlayingBeforeCall;
        if (decision.shouldAutoResume && event.shouldAutoResume !== false) {
          setStatusNotice(null);
          void startOrResumeTts({ fromVisible: false });
        } else if (statusRef.current === 'interrupted' || statusRef.current === 'paused') {
          setStatusNotice('Interruption ended. Tap Play to resume narration.');
        }
      }
    });
  }, [
    book.id,
    nextParagraph,
    pauseTts,
    prevParagraph,
    refreshVoices,
    settings.tts.resumeAfterCallPolicy,
    startOrResumeTts,
    stopTts,
  ]);

  const activeSegment = segments[activeSegmentIndex] || null;
  const activeSegmentId =
    settings.tts.highlightSpokenText &&
    (status === 'speaking' || status === 'paused' || status === 'interrupted') &&
    activeSegment
      ? activeSegment.id
      : null;

  return {
    capabilities,
    engines,
    voices,
    voicesLoaded,
    bookPrefs,
    savedTtsProgress,
    effectiveConfig,
    resolvedLang,
    voiceSelection,
    preparedChapter,
    segments,
    panelVisible,
    setPanelVisible,
    optInPrompt,
    requestTtsAction,
    dismissOptInPrompt,
    confirmEnableTts,
    status,
    pauseReason,
    statusNotice,
    activeSegmentIndex,
    activeSegment,
    activeSegmentId,
    sleepTimer,
    sleepRemainingMs,
    togglePlayPause,
    startOrResumeTts,
    startFromSelectedText,
    pauseTts,
    stopTts,
    nextParagraph,
    prevParagraph,
    nextChapterTts,
    prevChapterTts,
    setLiveRate,
    setLivePitch,
    setVoiceAndRestartIfSpeaking,
    setLanguageAndRestartIfSpeaking,
    updateEffectiveSetting,
    toggleBookOverride,
    resetBookPreferencesToDefaults,
    testVoice,
    configureSleepTimer,
    refreshVoices,
  };
}
