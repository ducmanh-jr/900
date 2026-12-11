package com.englishlearning.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class TtsPlaybackState(
    val isPlaying: Boolean = false,
    val activeLineIndex: Int = -1,
    val totalLines: Int = 0
)

@Singleton
class TtsManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private var ready = false
    private lateinit var tts: TextToSpeech
    private var pendingAction: (() -> Unit)? = null
    private var supportedLocales: List<Locale> = emptyList()

    private val _playbackState = MutableStateFlow(TtsPlaybackState())
    val playbackState: StateFlow<TtsPlaybackState> = _playbackState.asStateFlow()

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val candidateLocales = listOf(
                    Locale.US,
                    Locale.UK,
                    Locale.CANADA,
                    Locale("en", "AU")
                )
                supportedLocales = candidateLocales.filter { loc ->
                    val check = tts.isLanguageAvailable(loc)
                    check >= TextToSpeech.LANG_AVAILABLE
                }.ifEmpty { listOf(Locale.US) }

                val res = tts.setLanguage(supportedLocales.first())
                ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ready) {
                    tts.setLanguage(Locale.getDefault())
                    ready = true
                }
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val id = utteranceId ?: return
                        if (id.startsWith("dlg_")) {
                            val parts = id.split("_")
                            val idx = parts.getOrNull(1)?.toIntOrNull() ?: -1
                            val total = parts.getOrNull(2)?.toIntOrNull() ?: 0
                            _playbackState.value = TtsPlaybackState(
                                isPlaying = true,
                                activeLineIndex = idx,
                                totalLines = total
                            )
                        } else if (!id.startsWith("pause_")) {
                            _playbackState.value = TtsPlaybackState(isPlaying = true, activeLineIndex = 0, totalLines = 1)
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        val id = utteranceId ?: return
                        if (id.startsWith("dlg_")) {
                            val parts = id.split("_")
                            val idx = parts.getOrNull(1)?.toIntOrNull() ?: -1
                            val total = parts.getOrNull(2)?.toIntOrNull() ?: 0
                            if (idx >= total - 1) {
                                _playbackState.value = TtsPlaybackState(isPlaying = false, activeLineIndex = -1, totalLines = 0)
                            }
                        } else if (!id.startsWith("pause_")) {
                            _playbackState.value = TtsPlaybackState()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _playbackState.value = TtsPlaybackState()
                    }
                })
                pendingAction?.let { act ->
                    pendingAction = null
                    act()
                }
            }
        }
    }

    fun speak(
        text: String,
        speed: Float = 1.0f,
        pitch: Float = 1.0f,
        flush: Boolean = true,
        accentIndex: Int = 0
    ) {
        if (text.isBlank()) return
        if (!ready) {
            pendingAction = { speak(text, speed, pitch, flush, accentIndex) }
            return
        }
        applyLocaleByIndex(accentIndex)
        tts.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        tts.setPitch(pitch.coerceIn(0.75f, 1.25f))
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts.speak(text, mode, null, "single_${System.nanoTime()}")
    }

    /**
     * Speaks English word -> brief pause -> Vietnamese meaning (if VI voice available) -> English example.
     */
    fun speakBilingualWord(
        englishWord: String,
        viMeaning: String,
        exampleEn: String,
        speed: Float = 1.0f,
        accentIndex: Int = 0
    ) {
        if (!ready) return
        tts.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        tts.setPitch(1.0f)
        applyLocaleByIndex(accentIndex)
        tts.speak(englishWord, TextToSpeech.QUEUE_FLUSH, null, "hf_en_${System.nanoTime()}")
        tts.playSilentUtterance(650L, TextToSpeech.QUEUE_ADD, "hf_p1_${System.nanoTime()}")

        val viLocale = Locale("vi", "VN")
        val viAvail = tts.isLanguageAvailable(viLocale)
        if (viAvail >= TextToSpeech.LANG_AVAILABLE && viMeaning.isNotBlank()) {
            tts.setLanguage(viLocale)
            tts.speak(viMeaning, TextToSpeech.QUEUE_ADD, null, "hf_vi_${System.nanoTime()}")
            tts.playSilentUtterance(550L, TextToSpeech.QUEUE_ADD, "hf_p2_${System.nanoTime()}")
        }
        if (exampleEn.isNotBlank()) {
            applyLocaleByIndex(accentIndex)
            tts.speak(exampleEn, TextToSpeech.QUEUE_ADD, null, "hf_ex_${System.nanoTime()}")
        }
    }

    /**
     * Speaks Listening Part 1/2 prompts & options cleanly with natural pauses between choices.
     */
    fun speakWithPauses(segments: List<String>, speed: Float = 1.0f, pauseMs: Long = 380L, accentIndex: Int = 0) {
        val cleanSegments = segments.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanSegments.isEmpty()) return
        if (!ready) {
            pendingAction = { speakWithPauses(cleanSegments, speed, pauseMs, accentIndex) }
            return
        }
        applyLocaleByIndex(accentIndex)
        tts.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        tts.setPitch(1.0f)
        cleanSegments.forEachIndexed { idx, seg ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(seg, mode, null, "dlg_${idx}_${cleanSegments.size}_${System.nanoTime()}")
            if (idx < cleanSegments.lastIndex) {
                tts.playSilentUtterance(pauseMs, TextToSpeech.QUEUE_ADD, "pause_${idx}_${System.nanoTime()}")
            }
        }
    }

    /**
     * Plays multi-line TOEIC Part 3/4 transcripts with distinct pitch + TOEIC accent per speaker role
     * (M:/M1:, W:/W1:, M2:, W2:) and brief turn pauses.
     */
    fun speakDialogue(rawAudioText: String, speed: Float = 1.0f, preferredAccentIndex: Int = 0) {
        if (rawAudioText.isBlank()) return
        if (!ready) {
            pendingAction = { speakDialogue(rawAudioText, speed, preferredAccentIndex) }
            return
        }
        val lines = parseDialogueLines(rawAudioText)
        if (lines.isEmpty()) return
        tts.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        val baseOffset = if (preferredAccentIndex == 1) 1 else 0
        lines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            val (pitch, accentIdx) = when {
                trimmed.startsWith("M2:", ignoreCase = true) -> 0.94f to (2 + baseOffset)
                trimmed.startsWith("W2:", ignoreCase = true) -> 1.18f to (3 + baseOffset)
                trimmed.startsWith("M:", ignoreCase = true) || trimmed.startsWith("M1:", ignoreCase = true) -> 0.88f to (0 + baseOffset)
                trimmed.startsWith("W:", ignoreCase = true) || trimmed.startsWith("W1:", ignoreCase = true) -> 1.13f to (1 + baseOffset)
                else -> 1.0f to (baseOffset + idx)
            }
            val clean = trimmed.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "")
            applyLocaleByIndex(accentIdx)
            tts.setPitch(pitch.coerceIn(0.75f, 1.25f))
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(clean, mode, null, "dlg_${idx}_${lines.size}_${System.nanoTime()}")
            if (idx < lines.lastIndex) {
                tts.playSilentUtterance(240L, TextToSpeech.QUEUE_ADD, "pause_${idx}_${System.nanoTime()}")
            }
        }
    }

    private fun applyLocaleByIndex(index: Int) {
        if (supportedLocales.isNotEmpty()) {
            val loc = supportedLocales[index % supportedLocales.size]
            tts.setLanguage(loc)
        }
    }

    fun parseDialogueLines(rawAudioText: String): List<String> =
        rawAudioText
            .replace(Regex("(?<=\\S)\\s+(?=[MW][12]?:)"), "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

    fun stop() {
        pendingAction = null
        if (::tts.isInitialized) {
            tts.stop()
        }
        _playbackState.value = TtsPlaybackState()
    }

    fun shutdown() {
        pendingAction = null
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        _playbackState.value = TtsPlaybackState()
    }
}
