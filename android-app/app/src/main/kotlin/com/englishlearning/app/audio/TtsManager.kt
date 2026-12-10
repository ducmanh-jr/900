package com.englishlearning.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TtsManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private var ready = false
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts.setLanguage(Locale.US)
                ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ready) {
                    tts.setLanguage(Locale.getDefault())
                    ready = true
                }
            }
        }
    }

    fun speak(text: String, speed: Float = 1.0f, pitch: Float = 1.0f, flush: Boolean = true) {
        if (!ready || text.isBlank()) return
        tts.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        tts.setPitch(pitch.coerceIn(0.75f, 1.25f))
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts.speak(text, mode, null, "${text.hashCode()}-${System.nanoTime()}")
    }

    /**
     * Plays multi-line TOEIC Part 3/4 transcripts with distinct pitch per speaker role (M: vs W:).
     */
    fun speakDialogue(rawAudioText: String, speed: Float = 1.0f) {
        if (!ready || rawAudioText.isBlank()) return
        val lines = parseDialogueLines(rawAudioText)
        if (lines.isEmpty()) return
        lines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            val isMale = trimmed.startsWith("M:", ignoreCase = true) || trimmed.startsWith("M1:", ignoreCase = true)
            val isFemale = trimmed.startsWith("W:", ignoreCase = true) || trimmed.startsWith("W1:", ignoreCase = true)
            val clean = trimmed.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "")
            val pitch = when {
                isMale -> 0.88f
                isFemale -> 1.14f
                else -> 1.0f
            }
            speak(clean, speed = speed, pitch = pitch, flush = idx == 0)
        }
    }

    fun parseDialogueLines(rawAudioText: String): List<String> =
        rawAudioText
            .replace(Regex("(?<=\\S)\\s+(?=[MW][12]?:)"), "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

    fun stop() {
        if (::tts.isInitialized) {
            tts.stop()
        }
    }

    fun shutdown() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
    }
}
