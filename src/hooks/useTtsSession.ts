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
}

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
}: UseTtsSessionParams) {
  const [capabilities, setCapabilities] = useState<TtsCapabilities>(() => ttsBridge.getCapabilities());
  const [engines, setEngines] = useState<TtsEngineDescriptor[]>([]);
  const [voices, setVoices] = useState<TtsVoiceDescriptor[]>([]);
  const [voicesLoaded, setVoicesLoaded] = useState(false);

  const [bookPrefs, setBookPrefs] = useState<TtsBookPreferences | null>(null);
  const [savedTtsProgress, setSavedTtsProgress] = useState<TtsBookProgress | null>(null);

  const [panelVisible, setPanelVisible] = useState(false);
  const [status, setStatus] = useState<TtsEngineStatus>(() =>
    ttsBridge.getCapabilities().available ? 'ready' : 'unavailable'
  );
  const [pauseReason, setPauseReason] = useState<TtsPauseReason>('none');
  const [activeSegmentIndex, setActiveSegmentIndex] = useState(0);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);

  const [sleepTimer, setSleepTimer] = useState<TtsSleepTimerState>(() =>
    readPersistedSleepTimer(book.id)
  );
  const [sleepRemainingMs, setSleepRemainingMs] = useState<number>(() =>
    computeSleepTimerRemainingMs(readPersistedSleepTimer(book.id))
  );

  // Prepare deterministic TTS segment map for current chapter HTML without modifying stored EPUB
  const preparedChapter: PreparedChapterTts = useMemo(
    () => prepareChapterTtsData(processedChapterHtml, chapterIndex),
    [processedChapterHtml, chapterIndex]
  );

  const segments = preparedChapter.segments;

  // Refs for authoritative async queue control (eliminates stale closures & overlapping queues)
  const generationRef = useRef(0);
  const statusRef = useRef<TtsEngineStatus>(status);
  statusRef.current = status;
  const activeSegmentIndexRef = useRef(activeSegmentIndex);
  activeSegmentIndexRef.current = activeSegmentIndex;
  const chapterIndexRef = useRef(chapterIndex);
  chapterIndexRef.current = chapterIndex;
  const segmentsRef = useRef<TtsSegment[]>(segments);
  segmentsRef.current = segments;
  const chaptersRef = useRef<ChapterData[]>(chapters);
  chaptersRef.current = chapters;

  const wasPlayingBeforeCallRef = useRef(false);
  const hasAudioFocusRef = useRef(true);
  const pendingStartRef = useRef<{
    targetChapterIndex: number;
    targetSegmentIndex: number;
    autoplay: boolean;
  } | null>(null);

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

  // Load engines & voices on mount / engine switch
  const refreshVoices = useCallback(async (engineId?: string) => {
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

  useEffect(() => {
    void refreshVoices(effectiveConfig.engineId);
  }, [effectiveConfig.engineId, refreshVoices]);

  // Load per-book preferences & TTS progress whenever book switches
  useEffect(() => {
    let cancelled = false;
    generationRef.current += 1;
    void ttsBridge.stop();
    setPanelVisible(false);
    setStatus(ttsBridge.getCapabilities().available ? 'ready' : 'unavailable');
    setPauseReason('none');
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

      // Inform user gracefully if saved voice is no longer installed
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

  // Cleanup on unmount
  useEffect(() => {
    return () => {
      generationRef.current += 1;
      void ttsBridge.stop();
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

  const stopTts = useCallback(async () => {
    generationRef.current += 1;
    wasPlayingBeforeCallRef.current = false;
    pendingStartRef.current = null;
    await ttsBridge.stop();
    setStatus(capabilities.available ? 'stopped' : 'unavailable');
    setPauseReason('user');
    setPanelVisible(false);
    // Do not keep sleep timer dangling after explicit stop
    const cleared = createSleepTimerState(book.id, 'off', 0);
    setSleepTimer(cleared);
    setSleepRemainingMs(0);
    persistSleepTimer(cleared);
    await ttsBridge.updateNowPlaying({
      bookId: book.id,
      bookTitle: book.title,
      chapterTitle: chaptersRef.current[chapterIndexRef.current]?.title || '',
      progressPercent: 0,
      isPlaying: false,
    });
  }, [book.id, book.title, capabilities.available]);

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
      await ttsBridge.updateNowPlaying({
        bookId: book.id,
        bookTitle: book.title,
        chapterTitle: ch?.title || '',
        segmentLabel: `${activeSegmentIndexRef.current + 1} / ${segCount}`,
        progressPercent: Math.round(((activeSegmentIndexRef.current + 1) / segCount) * 100),
        isPlaying: false,
      });
    },
    [book.id, book.title, persistCurrentTtsPosition]
  );

  // Core speak driver for a specific segment & chunk queue inside current chapter
  const speakSegmentAt = useCallback(
    async (segIndex: number) => {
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
          generationRef.current += 1;
          await ttsBridge.stop();
          setStatus('stopped');
          setPauseReason('end_of_book');
          onToast('Reached end of book');
        }
        return;
      }

      const clampedIdx = Math.max(0, Math.min(list.length - 1, segIndex));
      const seg = list[clampedIdx];
      const gen = ++generationRef.current;
      const cfg = effectiveConfigRef.current;
      const lang = resolveEffectiveTtsLanguage(cfg.language, book.language).effectiveLang;
      const pickedVoice = voiceSelectionRef.current.voice;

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
      });

      const chunks = splitSpeakableChunks(seg.text, 360);
      if (chunks.length === 0) {
        if (generationRef.current === gen) {
          void speakSegmentAt(clampedIdx + 1);
        }
        return;
      }

      const speakChunkIdx = async (chunkIdx: number): Promise<void> => {
        if (generationRef.current !== gen) return;
        if (chunkIdx >= chunks.length) {
          void speakSegmentAt(clampedIdx + 1);
          return;
        }
        const utteranceId = `bf_utt_${gen}_${clampedIdx}_${chunkIdx}`;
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
          resumeAfterCallPolicy: settings.tts.resumeAfterCallPolicy as TtsResumeAfterCallPolicy,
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
      settings.tts.resumeAfterCallPolicy,
      sleepTimer.mode,
    ]
  );

  // Trigger pending cross-chapter autoplay once new chapter segments settle
  useEffect(() => {
    const pending = pendingStartRef.current;
    if (!pending || pending.targetChapterIndex !== chapterIndex) return;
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
  }, [chapterIndex, segments, speakSegmentAt]);

  const startOrResumeTts = useCallback(
    async (opts?: { fromVisible?: boolean; resumeSaved?: boolean }) => {
      if (!ttsBridge.getCapabilities().available) {
        setPanelVisible(true);
        setStatus('unavailable');
        setStatusNotice('Speech synthesis is unavailable in this browser.');
        return;
      }

      setPanelVisible(true);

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
      if (opts?.fromVisible && findVisibleStartSegmentId) {
        const visibleId = findVisibleStartSegmentId();
        if (visibleId) {
          const foundIdx = segmentsRef.current.findIndex((s) => s.id === visibleId);
          if (foundIdx >= 0) startSegIdx = foundIdx;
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
      onNavigateToChapter,
      onToast,
      savedTtsProgress,
      speakSegmentAt,
    ]
  );

  const startFromSelectedText = useCallback(
    async (selectedText: string) => {
      if (!ttsBridge.getCapabilities().available) {
        setPanelVisible(true);
        setStatus('unavailable');
        setStatusNotice('Speech synthesis is unavailable in this browser.');
        return;
      }
      const norm = selectedText.replace(/\s+/g, ' ').trim().toLowerCase();
      setPanelVisible(true);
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
    [speakSegmentAt, startOrResumeTts]
  );

  const togglePlayPause = useCallback(async () => {
    if (statusRef.current === 'speaking') {
      await pauseTts('user');
    } else {
      await startOrResumeTts({ fromVisible: statusRef.current === 'ready' || statusRef.current === 'stopped' });
    }
  }, [pauseTts, startOrResumeTts]);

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
        void refreshVoices(effectiveConfigRef.current.engineId);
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
        void stopTts();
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
