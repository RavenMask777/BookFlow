package app.bookflow.reader

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import java.util.UUID

/**
 * Strictly in-process, zero-permission offline Text-to-Speech controller.
 *
 * Uses Android's `TextToSpeech` filtered exclusively to offline local voices
 * (`!voice.isNetworkConnectionRequired` and no `KEY_FEATURE_NETWORK_SYNTHESIS` flag).
 * Handles audio focus and runtime `ACTION_AUDIO_BECOMING_NOISY` pauses with NO manifest
 * `<service>`, `<receiver>`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, or `WAKE_LOCK`.
 */
@Stable
internal class OfflineTtsController(
    private val context: Context,
    private val onStatusMessage: (String) -> Unit,
    private val onChapterFinished: () -> Unit,
    private val onSpeechHighlight: (SpeechHighlightUpdate?) -> Unit = {}
) : TextToSpeech.OnInitListener {

    data class SpeechHighlightUpdate(
        val elementId: String?,
        val structuralPath: String,
        val text: String,
        val wordStart: Int,
        val wordEnd: Int,
        val chunkOffsetHint: Int = -1,
        val isSubChunk: Boolean = false
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var tts: TextToSpeech? = null
    private var initialized = false
    private var initFailed = false
    private var pendingStartAfterInit = false
    private var paragraphs: List<String> = emptyList()
    private var utteranceMeta: List<OfflineTtsQueue.SpokenUtteranceMeta> = emptyList()
    private var noisyReceiverRegistered = false
    private var activeFocusRequest: AudioFocusRequest? = null
    private var pausedByAudioFocus = false
    private var sleepDeadlineEpochMs = 0L
    private var currentUtteranceId: String? = null
    private val idleReleaseRunnable = Runnable {
        if (!isActive && !isPaused && tts != null) {
            runCatching { tts?.shutdown() }
            tts = null
            initialized = false
        }
    }

    var isActive by mutableStateOf(false)
        private set
    var isPaused by mutableStateOf(false)
        private set
    var currentParagraphIndex by mutableIntStateOf(0)
        private set
    var totalParagraphs by mutableIntStateOf(0)
        private set
    var currentPreviewText by mutableStateOf("")
        private set
    var voiceLabel by mutableStateOf("Offline Voice")
        private set
    var rate by mutableFloatStateOf(1.0f)
        private set
    var pitch by mutableFloatStateOf(1.0f)
        private set
    var sleepTimer by mutableStateOf(TtsSleepTimerOption.OFF)
        private set
    private var preferredLanguageTag: String? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        mainHandler.post {
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> {
                    if (isActive && !isPaused) pauseInternal(fromFocusLoss = false)
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    if (isActive && !isPaused) pauseInternal(fromFocusLoss = true)
                }
                AudioManager.AUDIOFOCUS_GAIN -> {
                    if (isActive && isPaused && pausedByAudioFocus) {
                        pausedByAudioFocus = false
                        resume()
                    }
                }
            }
        }
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && isActive && !isPaused) {
                pauseInternal(fromFocusLoss = false)
                onStatusMessage("Read Aloud paused — audio output disconnected")
            }
        }
    }

    fun applySavedSpeechSettings(savedRate: Float, savedPitch: Float) {
        rate = OfflineTtsQueue.clampRate(savedRate)
        pitch = OfflineTtsQueue.clampPitch(savedPitch)
        tts?.setSpeechRate(rate)
        tts?.setPitch(pitch)
    }

    fun startWithParagraphs(
        newParagraphs: List<String>,
        startIndex: Int = 0,
        languageTag: String? = preferredLanguageTag,
        newUtteranceMeta: List<OfflineTtsQueue.SpokenUtteranceMeta> = emptyList()
    ) {
        preferredLanguageTag = languageTag?.trim()?.takeIf { it.isNotEmpty() }
        val paired = buildAlignedPairs(newParagraphs, newUtteranceMeta)
        if (paired.isEmpty()) {
            onStatusMessage("No readable text found in this chapter")
            return
        }
        paragraphs = paired.map { it.first }
        utteranceMeta = paired.map { it.second }
        totalParagraphs = paragraphs.size
        currentParagraphIndex = OfflineTtsQueue.clampIndex(startIndex, paragraphs.size)
        currentPreviewText = paragraphs[currentParagraphIndex].take(120)
        isActive = true
        isPaused = false
        pausedByAudioFocus = false
        sleepDeadlineEpochMs = OfflineTtsQueue.computeDeadlineEpochMs(sleepTimer, System.currentTimeMillis())

        mainHandler.removeCallbacks(idleReleaseRunnable)
        if (tts == null && !initFailed) {
            pendingStartAfterInit = true
            tts = TextToSpeech(context.applicationContext, this)
            return
        }
        if (initFailed || !initialized) {
            stop()
            onStatusMessage("Offline TTS engine unavailable on this device")
            return
        }
        applyPreferredVoiceIfReady()
        speakCurrentParagraph()
    }

    fun replaceChapterParagraphsAndContinue(
        newParagraphs: List<String>,
        languageTag: String? = preferredLanguageTag,
        newUtteranceMeta: List<OfflineTtsQueue.SpokenUtteranceMeta> = emptyList()
    ) {
        if (!isActive || isPaused) return
        preferredLanguageTag = languageTag?.trim()?.takeIf { it.isNotEmpty() }
        val paired = buildAlignedPairs(newParagraphs, newUtteranceMeta)
        if (paired.isEmpty()) {
            handleChapterEnd()
            return
        }
        paragraphs = paired.map { it.first }
        utteranceMeta = paired.map { it.second }
        totalParagraphs = paragraphs.size
        currentParagraphIndex = 0
        currentPreviewText = paragraphs[0].take(120)
        applyPreferredVoiceIfReady()
        speakCurrentParagraph()
    }

    private fun buildAlignedPairs(
        rawParagraphs: List<String>,
        rawMeta: List<OfflineTtsQueue.SpokenUtteranceMeta>
    ): List<Pair<String, OfflineTtsQueue.SpokenUtteranceMeta>> {
        val out = mutableListOf<Pair<String, OfflineTtsQueue.SpokenUtteranceMeta>>()
        for (i in rawParagraphs.indices) {
            val cleaned = rawParagraphs[i].trim()
            if (cleaned.isEmpty()) continue
            val meta = rawMeta.getOrNull(i) ?: OfflineTtsQueue.SpokenUtteranceMeta(null, "root")
            out.add(cleaned to meta)
        }
        return out
    }

    fun togglePauseResume() {
        if (!isActive) return
        if (isPaused) resume() else pauseInternal(fromFocusLoss = false)
    }

    fun pause() {
        if (isActive && !isPaused) {
            pauseInternal(fromFocusLoss = false)
        }
    }

    private fun pauseInternal(fromFocusLoss: Boolean) {
        isPaused = true
        pausedByAudioFocus = fromFocusLoss
        currentUtteranceId = null
        tts?.stop()
        unregisterNoisyReceiver()
        if (!fromFocusLoss) abandonAudioFocus()
    }

    fun resume() {
        if (!isActive) return
        if (OfflineTtsQueue.shouldStopForSleepTimer(
                sleepTimer,
                sleepDeadlineEpochMs,
                System.currentTimeMillis(),
                reachedChapterEnd = false
            )
        ) {
            stop()
            onStatusMessage("Sleep timer ended")
            return
        }
        isPaused = false
        pausedByAudioFocus = false
        speakCurrentParagraph()
    }

    fun nextParagraph() {
        if (!isActive || paragraphs.isEmpty()) return
        val next = OfflineTtsQueue.nextIndex(currentParagraphIndex, paragraphs.size)
        if (next == null) {
            handleChapterEnd()
            return
        }
        currentParagraphIndex = next
        currentPreviewText = paragraphs[next].take(120)
        if (!isPaused) speakCurrentParagraph() else emitHighlight(wordStart = -1, wordEnd = -1)
    }

    fun prevParagraph() {
        if (!isActive || paragraphs.isEmpty()) return
        val prev = OfflineTtsQueue.prevIndex(currentParagraphIndex, paragraphs.size)
        currentParagraphIndex = prev
        currentPreviewText = paragraphs[prev].take(120)
        if (!isPaused) speakCurrentParagraph() else emitHighlight(wordStart = -1, wordEnd = -1)
    }

    fun adjustRate(delta: Float) {
        updateRate(rate + delta)
    }

    fun updateRate(nextRate: Float) {
        rate = OfflineTtsQueue.clampRate(nextRate)
        tts?.setSpeechRate(rate)
        if (isActive && !isPaused) speakCurrentParagraph()
    }

    fun adjustPitch(delta: Float) {
        updatePitch(pitch + delta)
    }

    fun updatePitch(nextPitch: Float) {
        pitch = OfflineTtsQueue.clampPitch(nextPitch)
        tts?.setPitch(pitch)
        if (isActive && !isPaused) speakCurrentParagraph()
    }

    fun setSleepTimerOption(option: TtsSleepTimerOption) {
        sleepTimer = option
        sleepDeadlineEpochMs = OfflineTtsQueue.computeDeadlineEpochMs(option, System.currentTimeMillis())
    }

    fun stop() {
        pendingStartAfterInit = false
        isActive = false
        isPaused = false
        pausedByAudioFocus = false
        sleepDeadlineEpochMs = 0L
        currentUtteranceId = null
        currentPreviewText = ""
        utteranceMeta = emptyList()
        tts?.stop()
        unregisterNoisyReceiver()
        abandonAudioFocus()
        onSpeechHighlight(null)
        mainHandler.removeCallbacks(idleReleaseRunnable)
        if (tts != null) {
            mainHandler.postDelayed(idleReleaseRunnable, 120_000L)
        }
    }

    fun release() {
        mainHandler.removeCallbacks(idleReleaseRunnable)
        stop()
        mainHandler.removeCallbacks(idleReleaseRunnable)
        runCatching { tts?.shutdown() }
        tts = null
        initialized = false
    }

    override fun onInit(status: Int) {
        mainHandler.post {
            val engine = tts ?: return@post
            if (status != TextToSpeech.SUCCESS) {
                initFailed = true
                pendingStartAfterInit = false
                stop()
                onStatusMessage("Offline TTS engine unavailable")
                return@post
            }

            val offlineVoice = selectOfflineLocalVoice(engine)
            if (offlineVoice == null) {
                pendingStartAfterInit = false
                release()
                onStatusMessage("No offline TTS voice installed — download one in Android Settings")
                return@post
            }

            runCatching { engine.voice = offlineVoice }
            voiceLabel = offlineVoice.locale.displayLanguage.ifBlank { "Offline Voice" }
            engine.setSpeechRate(rate)
            engine.setPitch(pitch)
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId != currentUtteranceId) return@post
                        if (!isActive || isPaused) return@post
                        emitHighlight(wordStart = start, wordEnd = end)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId != currentUtteranceId) return@post
                        if (isActive && !isPaused) {
                            stop()
                            onStatusMessage("Offline TTS playback stopped")
                        }
                    }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId != currentUtteranceId) return@post
                        if (!isActive || isPaused) return@post
                        if (OfflineTtsQueue.shouldStopForSleepTimer(
                                sleepTimer,
                                sleepDeadlineEpochMs,
                                System.currentTimeMillis(),
                                reachedChapterEnd = false
                            )
                        ) {
                            stop()
                            onStatusMessage("Sleep timer ended")
                            return@post
                        }
                        val next = OfflineTtsQueue.nextIndex(currentParagraphIndex, paragraphs.size)
                        if (next != null) {
                            currentParagraphIndex = next
                            currentPreviewText = paragraphs[next].take(120)
                            speakCurrentParagraph()
                        } else {
                            handleChapterEnd()
                        }
                    }
                }
            })

            initialized = true
            if (pendingStartAfterInit && isActive && !isPaused) {
                pendingStartAfterInit = false
                speakCurrentParagraph()
            }
        }
    }

    private fun handleChapterEnd() {
        if (OfflineTtsQueue.shouldStopForSleepTimer(
                sleepTimer,
                sleepDeadlineEpochMs,
                System.currentTimeMillis(),
                reachedChapterEnd = true
            )
        ) {
            stop()
            onStatusMessage("Sleep timer stopped at chapter end")
            return
        }
        onChapterFinished()
    }

    private fun applyPreferredVoiceIfReady() {
        val engine = tts ?: return
        if (!initialized) return
        val offlineVoice = selectOfflineLocalVoice(engine) ?: return
        runCatching { engine.voice = offlineVoice }
        voiceLabel = offlineVoice.locale.displayLanguage.ifBlank { "Offline Voice" }
    }

    private fun selectOfflineLocalVoice(engine: TextToSpeech): Voice? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val offlineVoices = voices.filter { v ->
            val features = v.features
            val requiresNetworkFlag = features?.contains(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS) == true
            !v.isNetworkConnectionRequired && !requiresNetworkFlag
        }
        if (offlineVoices.isEmpty()) return null
        val chosenIdx = OfflineTtsQueue.selectPreferredVoiceIndex(
            voiceLocales = offlineVoices.map { it.locale },
            preferredLanguageTag = preferredLanguageTag,
            deviceLocale = Locale.getDefault()
        )
        return offlineVoices.getOrNull(chosenIdx) ?: offlineVoices.first()
    }

    private fun speakCurrentParagraph() {
        val engine = tts ?: return
        val displayText = paragraphs.getOrNull(currentParagraphIndex) ?: return
        val spokenText = utteranceMeta.getOrNull(currentParagraphIndex)?.spokenText ?: displayText
        if (!requestAudioFocus()) {
            pauseInternal(fromFocusLoss = false)
            onStatusMessage("Audio focus unavailable")
            return
        }
        registerNoisyReceiver()
        engine.setSpeechRate(rate)
        engine.setPitch(pitch)
        val utteranceId = "bf-tts-${currentParagraphIndex}-${UUID.randomUUID()}"
        currentUtteranceId = utteranceId
        emitHighlight(wordStart = -1, wordEnd = -1)
        engine.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun emitHighlight(wordStart: Int, wordEnd: Int) {
        val text = paragraphs.getOrNull(currentParagraphIndex) ?: return
        val meta = utteranceMeta.getOrNull(currentParagraphIndex)
            ?: OfflineTtsQueue.SpokenUtteranceMeta(null, "root")
        val (mappedStart, mappedEnd) = if (
            wordStart >= 0 && wordEnd > wordStart && meta.pronunciationSegments.isNotEmpty()
        ) {
            SpokenTextTransform(
                displayText = text,
                spokenText = meta.spokenText ?: text,
                segments = meta.pronunciationSegments
            ).mapSpokenRangeToDisplay(wordStart, wordEnd)
        } else {
            wordStart to wordEnd
        }
        onSpeechHighlight(
            SpeechHighlightUpdate(
                elementId = meta.elementId,
                structuralPath = meta.structuralPath,
                text = text,
                wordStart = mappedStart,
                wordEnd = mappedEnd,
                chunkOffsetHint = meta.chunkOffsetHint,
                isSubChunk = meta.isSubChunk
            )
        )
    }

    private fun requestAudioFocus(): Boolean {
        val req = activeFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(focusListener, mainHandler)
            .build()
            .also { activeFocusRequest = it }
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        activeFocusRequest?.let {
            runCatching { audioManager.abandonAudioFocusRequest(it) }
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(becomingNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(becomingNoisyReceiver, filter)
            }
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { context.unregisterReceiver(becomingNoisyReceiver) }
        noisyReceiverRegistered = false
    }
}
