package com.vibecodingjapan.llrassistant.data.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class WordSpeaker(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var currentAccent: SpeechAccent = SpeechAccent.US

    private val _speakingWord = MutableStateFlow<String?>(null)
    val speakingWord: StateFlow<String?> = _speakingWord.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                applyLanguage(StudyLanguage.ENGLISH, currentAccent)
                tts?.setSpeechRate(0.92f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        _speakingWord.value = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingWord.value = null
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _speakingWord.value = null
                    }
                })
            }
        }
    }

    fun setAccent(accent: SpeechAccent) {
        currentAccent = accent
        if (isReady) {
            applyLanguage(StudyLanguage.ENGLISH, accent)
        }
    }

    private fun applyLanguage(language: StudyLanguage, accent: SpeechAccent) {
        val locale = when (language) {
            StudyLanguage.ENGLISH -> when (accent) {
                SpeechAccent.US -> Locale.US
                SpeechAccent.UK -> Locale.UK
            }

            StudyLanguage.JAPANESE -> Locale.JAPANESE
        }
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = if (language == StudyLanguage.JAPANESE) Locale.JAPAN else Locale.ENGLISH
            tts?.setLanguage(fallback)
        }
    }

    fun speak(
        word: String,
        language: StudyLanguage = StudyLanguage.ENGLISH,
        accent: SpeechAccent? = null
    ) {
        val clean = word.trim()
        if (clean.isEmpty() || !isReady) return
        applyLanguage(language, accent ?: currentAccent)
        _speakingWord.value = clean.lowercase()
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        tts?.stop()
        _speakingWord.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _speakingWord.value = null
    }
}
