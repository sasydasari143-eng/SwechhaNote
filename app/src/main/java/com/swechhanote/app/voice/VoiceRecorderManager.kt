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
    private var currentLanguage = "te-IN"
    private val committedSegments = mutableListOf<String>()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun setManualTranscript(text: String) {
        committedSegments.clear()
        if (text.isNotBlank()) committedSegments.add(text)
        _transcript.value = text
    }

    fun clear() {
        stopListening()
        committedSegments.clear()
        _transcript.value = ""
        _errorMessage.value = null
        _rmsLevel.value = 0f
    }

    fun startListening(languageTag: String = "te-IN") {
        currentLanguage = languageTag
        _errorMessage.value = null
        if (!isAvailable()) {
            _errorMessage.value = "ఈ డివైజ్‌లో Google Voice Recognition అందుబాటులో లేదు. మీరు కింద టైప్ చేసి AI అనలైజ్ చేయవచ్చు."
            return
        }
        shouldKeepListening = true
        mainHandler.post { startRecognizerInternal() }
    }

    fun pauseListening() {
        shouldKeepListening = false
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
        _isListening.value = false
        _rmsLevel.value = 0f
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
        }
    }

    private fun startRecognizerInternal() {
        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _errorMessage.value = null
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _rmsLevel.value = 0.1f
                }

                override fun onError(error: Int) {
                    _rmsLevel.value = 0f
                    if (shouldKeepListening && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        mainHandler.postDelayed({
                            if (shouldKeepListening) startRecognizerInternal()
                        }, 250)
                        return
                    }
                    _isListening.value = false
                    _errorMessage.value = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "మైక్రోఫోన్ ఆడియో సమస్య"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "మైక్రోఫోన్ అనుమతి (Permission) అవసరం"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "వాయిస్ గుర్తింపుకు ఇంటర్నెట్ అవసరం"
                        else -> "వాయిస్ వినబడలేదు — మళ్ళీ ప్రయత్నించండి"
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        committedSegments.add(best)
                        _transcript.value = committedSegments.joinToString(" ")
                    }
                    if (shouldKeepListening) {
                        mainHandler.postDelayed({
                            if (shouldKeepListening) startRecognizerInternal()
                        }, 180)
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
                        val prefix = committedSegments.joinToString(" ")
                        _transcript.value = if (prefix.isEmpty()) partial else "$prefix $partial"
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguage)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            _errorMessage.value = e.message ?: "వాయిస్ స్టార్ట్ కాలేదు"
        }
    }
}