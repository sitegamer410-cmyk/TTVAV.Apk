package com.example.data.media

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TTS_TAG = "VoiceSynthesizer"

class VoiceSynthesizer(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isUnavailable = MutableStateFlow(false)
    val isUnavailable: StateFlow<Boolean> = _isUnavailable.asStateFlow()

    private var onCompleteCallback: (() -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TTS_TAG, "Failed to initialize TextToSpeech", e)
            _isUnavailable.value = true
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    onCompleteCallback?.invoke()
                    onCompleteCallback = null
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    onCompleteCallback = null
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    onCompleteCallback = null
                }
            })
        } else {
            _isUnavailable.value = true
            Log.w(TTS_TAG, "TTS initialization returned status=$status")
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        pitch: Float = 1.0f,
        speechRate: Float = 1.0f,
        onDone: (() -> Unit)? = null
    ): Boolean {
        val engine = tts ?: return false
        if (!isReady || text.isBlank()) return false

        val locale = when (language) {
            AppLanguage.BN -> Locale.forLanguageTag("bn-BD")
            AppLanguage.EN -> Locale.US
            AppLanguage.BANGLISH -> Locale.ENGLISH
        }

        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackLocale = if (language == AppLanguage.BN) {
                Locale.forLanguageTag("bn-IN")
            } else {
                Locale.US
            }
            val fallbackResult = engine.setLanguage(fallbackLocale)
            if (fallbackResult == TextToSpeech.LANG_MISSING_DATA || fallbackResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                _isUnavailable.value = true
                return false
            }
        }

        _isUnavailable.value = false
        engine.setPitch(pitch.coerceIn(0.6f, 1.8f))
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.8f))
        onCompleteCallback = onDone
        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.SUCCESS) {
            _isSpeaking.value = true
            return true
        }
        return false
    }

    fun stop() {
        try {
            onCompleteCallback = null
            tts?.stop()
        } catch (_: Exception) {
        } finally {
            _isSpeaking.value = false
        }
    }

    fun release() {
        try {
            stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
    }
}
