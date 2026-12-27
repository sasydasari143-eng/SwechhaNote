package com.swechhanote.app.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VoiceRecorderManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var shouldKeepListening = false
    private var isRestartPending = false
    private var currentLanguage = "te-IN"
    private val committedSegments = mutableListOf<String>()
    private var lastPartialText = ""

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val restartRunnable = Runnable {
        isRestartPending = false
        if (shouldKeepListening) {
            beginListeningSession()
        }
    }

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun setManualTranscript(text: String) {
        committedSegments.clear()
        lastPartialText = ""
        if (text.isNotBlank()) committedSegments.add(text)
        _transcript.value = text
    }

    fun appendExternalSpeech(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (lastPartialText.isNotBlank()) {
            committedSegments.add(lastPartialText)
            lastPartialText = ""
        }
        committedSegments.add(clean)
        _transcript.value = committedSegments.joinToString(" ")
        _errorMessage.value = null
    }

    fun clear() {
        stopListening()
        committedSegments.clear()
        lastPartialText = ""
        _transcript.value = ""
        _errorMessage.value = null
        _rmsLevel.value = 0f
    }

    fun startListening(languageTag: String = "te-IN") {
        currentLanguage = languageTag
        _errorMessage.value = null
        if (!isAvailable()) {
            _errorMessage.value = "ఈ ఫోన్‌లో డైరెక్ట్ మైక్ అందుబాటులో లేదు — కింద 'Google వాయిస్' బటన్ వాడండి."
            return
        }
        shouldKeepListening = true
        mainHandler.removeCallbacks(restartRunnable)
        isRestartPending = false
        mainHandler.post {
            _isListening.value = true
            beginListeningSession()
        }
    }

    fun pauseListening() {
        shouldKeepListening = false
        isRestartPending = false
        mainHandler.removeCallbacks(restartRunnable)
        commitPartialIfAny()
        _isListening.value = false
        _rmsLevel.value = 0f
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
        }
    }

    fun stopListening() {
        shouldKeepListening = false
        isRestartPending = false
        mainHandler.removeCallbacks(restartRunnable)
        commitPartialIfAny()
        _isListening.value = false
        _rmsLevel.value = 0f
        mainHandler.post {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
        }
    }

    private fun commitPartialIfAny() {
        val p = lastPartialText.trim()
        if (p.isNotEmpty()) {
            if (committedSegments.lastOrNull() != p) {
                committedSegments.add(p)
            }
            lastPartialText = ""
            _transcript.value = committedSegments.joinToString(" ")
        }
    }

    private fun scheduleSafeRestart(delayMs: Long) {
        if (!shouldKeepListening || isRestartPending) return
        isRestartPending = true
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun ensureRecognizer(): SpeechRecognizer {
        val existing = speechRecognizer
        if (existing != null) return existing
        val created = SpeechRecognizer.createSpeechRecognizer(context)
        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _errorMessage.value = null
            }

            override fun onBeginningOfSpeech() {
                _isListening.value = true
                _errorMessage.value = null
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.1f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0.12f
            }

            override fun onError(error: Int) {
                _rmsLevel.value = 0.08f
                commitPartialIfAny()

                if (!shouldKeepListening) {
                    _isListening.value = false
                    return
                }

                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        // Keep listening smoothly without flickering UI state
                        scheduleSafeRestart(650L)
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        try { speechRecognizer?.cancel() } catch (_: Exception) {}
                        scheduleSafeRestart(950L)
                    }
                    SpeechRecognizer.ERROR_CLIENT -> {
                        // Recreate recognizer cleanly once
                        try { speechRecognizer?.destroy() } catch (_: Exception) {}
                        speechRecognizer = null
                        scheduleSafeRestart(800L)
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        shouldKeepListening = false
                        _isListening.value = false
                        _errorMessage.value = "మైక్రోఫోన్ అనుమతి (Permission) అవసరం"
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        shouldKeepListening = false
                        _isListening.value = false
                        _errorMessage.value = "వాయిస్ గుర్తింపుకు ఇంటర్నెట్ అవసరం — చెక్ చేసి మళ్ళీ నొక్కండి"
                    }
                    else -> {
                        scheduleSafeRestart(900L)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                lastPartialText = ""
                if (best.isNotEmpty()) {
                    committedSegments.add(best)
                    _transcript.value = committedSegments.joinToString(" ")
                }
                if (shouldKeepListening) {
                    scheduleSafeRestart(450L)
                } else {
                    _isListening.value = false
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    lastPartialText = partial
                    val prefix = committedSegments.joinToString(" ")
                    _transcript.value = if (prefix.isEmpty()) partial else "$prefix $partial"
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        speechRecognizer = created
        return created
    }

    private fun beginListeningSession() {
        try {
            val recognizer = ensureRecognizer()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguage)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                // Generous silence thresholds so the mic stays open while user thinks & speaks!
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 10_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 8_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 60_000L)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            shouldKeepListening = false
            _isListening.value = false
            _errorMessage.value = e.message ?: "వాయిస్ స్టార్ట్ కాలేదు — 'Google వాయిస్' బటన్ వాడండి"
        }
    }
}