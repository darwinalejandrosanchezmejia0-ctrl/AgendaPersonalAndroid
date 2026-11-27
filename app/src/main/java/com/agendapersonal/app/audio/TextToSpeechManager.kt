package com.agendapersonal.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class TtsPlaybackStatus {
    IDLE, PLAYING, PAUSED
}

data class TtsState(
    val status: TtsPlaybackStatus = TtsPlaybackStatus.IDLE,
    val activeTitle: String = "",
    val currentChunk: Int = 0,
    val totalChunks: Int = 0
)

class TextToSpeechManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private var chunks: List<String> = emptyList()
    private var currentIndex = 0
    private var speechRate = 1.0f

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.language = Locale("es", "ES")
            tts?.setSpeechRate(speechRate)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (_state.value.status == TtsPlaybackStatus.PLAYING) {
                        if (currentIndex + 1 < chunks.size) {
                            currentIndex++
                            speakCurrentChunk()
                        } else {
                            _state.value = TtsState(status = TtsPlaybackStatus.IDLE)
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = TtsState(status = TtsPlaybackStatus.IDLE)
                }
            })
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.6f, 1.8f)
        tts?.setSpeechRate(speechRate)
    }

    fun speak(title: String, fullText: String) {
        if (!isReady || fullText.isBlank()) return
        chunks = fullText
            .split(Regex("(?<=[.!?\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(fullText.trim()) }
        currentIndex = 0
        _state.value = TtsState(
            status = TtsPlaybackStatus.PLAYING,
            activeTitle = title,
            currentChunk = 1,
            totalChunks = chunks.size
        )
        speakCurrentChunk()
    }

    fun pause() {
        if (_state.value.status == TtsPlaybackStatus.PLAYING) {
            tts?.stop()
            _state.value = _state.value.copy(status = TtsPlaybackStatus.PAUSED)
        }
    }

    fun resume() {
        if (_state.value.status == TtsPlaybackStatus.PAUSED && currentIndex < chunks.size) {
            _state.value = _state.value.copy(status = TtsPlaybackStatus.PLAYING)
            speakCurrentChunk()
        }
    }

    fun stop() {
        tts?.stop()
        chunks = emptyList()
        currentIndex = 0
        _state.value = TtsState(status = TtsPlaybackStatus.IDLE)
    }

    private fun speakCurrentChunk() {
        if (currentIndex >= chunks.size) return
        _state.value = _state.value.copy(currentChunk = currentIndex + 1, totalChunks = chunks.size)
        tts?.speak(chunks[currentIndex], TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
