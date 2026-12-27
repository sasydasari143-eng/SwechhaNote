package com.swechhanote.app.voice

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class VoiceRecorderManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordedAudioFile: File? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var shouldKeepListening = false
    private var isRestartPending = false
    private var isBeepMuted = false
    private var consecutiveErrors = 0
    private var currentLanguage = "te-IN"
    private val committedSegments = mutableListOf<String>()
    private var lastPartialText = ""

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isAudioMode = MutableStateFlow(false)
    val isAudioMode: StateFlow<Boolean> = _isAudioMode.asStateFlow()

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val restartRunnable = Runnable {
        isRestartPending = false
        if (shouldKeepListening && !_isAudioMode.value) {
            beginSpeechSession()
        }
    }

    private val audioMeterRunnable = object : Runnable {
        override fun run() {
            if (_isAudioMode.value && shouldKeepListening) {
                val amp = try { mediaRecorder?.maxAmplitude ?: 0 } catch (_: Exception) { 0 }
                val norm = (amp / 18000f).coerceIn(0.12f, 1f)
                _rmsLevel.value = norm
                mainHandler.postDelayed(this, 110L)
            }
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
        commitPartialIfAny()
        committedSegments.add(clean)
        _transcript.value = committedSegments.joinToString(" ")
        _errorMessage.value = null
    }

    fun clear() {
        stopAllAndGetAudioFile()
        recordedAudioFile?.delete()
        recordedAudioFile = null
        committedSegments.clear()
        lastPartialText = ""
        _transcript.value = ""
        _errorMessage.value = null
        _rmsLevel.value = 0f
    }

    /**
     * Starts continuous voice capture. Never pauses until user taps Stop!
     * @param nonStopAudioMode If true, uses MediaRecorder (zero pauses, zero beeps, sends full audio to Gemini).
     *                         If false, uses silent-restarting live SpeechRecognizer with beeps muted.
     */
    fun startContinuousRecording(languageTag: String = "te-IN", nonStopAudioMode: Boolean = false) {
        stopAllAndGetAudioFile()
        currentLanguage = languageTag
        _errorMessage.value = null
        _isAudioMode.value = nonStopAudioMode
        shouldKeepListening = true
        consecutiveErrors = 0
        isRestartPending = false

        if (nonStopAudioMode) {
            startMediaRecorderInternal()
        } else {
            if (!isAvailable()) {
                _errorMessage.value = "ఈ ఫోన్‌లో లైవ్ మైక్ అందుబాటులో లేదు — 'Google వాయిస్' లేదా 'నాన్‌స్టాప్ ఆడియో' వాడండి."
                shouldKeepListening = false
                _isListening.value = false
                return
            }
            mainHandler.post {
                _isListening.value = true
                muteSystemBeeps(true)
                beginSpeechSession()
            }
        }
    }

    fun stopAllAndGetAudioFile(): File? {
        shouldKeepListening = false
        isRestartPending = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.removeCallbacks(audioMeterRunnable)
        commitPartialIfAny()
        _isListening.value = false
        _rmsLevel.value = 0f

        // Release SpeechRecognizer synchronously on main thread so Gboard mic gets immediate access!
        val releaseSpeech = {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
            muteSystemBeeps(false)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            releaseSpeech()
        } else {
            mainHandler.post { releaseSpeech() }
        }

        // Stop MediaRecorder safely
        val rec = mediaRecorder
        mediaRecorder = null
        if (rec != null) {
            try {
                rec.stop()
            } catch (_: Exception) {
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
        }
        return recordedAudioFile?.takeIf { it.exists() && it.length() > 1000L }
    }

    fun stopListening() {
        stopAllAndGetAudioFile()
    }

    private fun startMediaRecorderInternal() {
        try {
            val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val outFile = File(dir, "swechha_${System.currentTimeMillis()}.m4a")
            recordedAudioFile = outFile

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(16_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _isListening.value = true
            mainHandler.post(audioMeterRunnable)
        } catch (e: Exception) {
            shouldKeepListening = false
            _isListening.value = false
            _errorMessage.value = "ఆడియో రికార్డింగ్ ప్రారంభం కాలేదు: ${e.message}"
        }
    }

    /**
     * Silences Android's system "ting-ting" beep whenever SpeechRecognizer silently restarts.
     */
    private fun muteSystemBeeps(mute: Boolean) {
        val am = audioManager ?: return
        if (mute == isBeepMuted) return
        try {
            val dir = if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
            am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, dir, 0)
            am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, dir, 0)
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
            isBeepMuted = mute
        } catch (_: SecurityException) {
            // Device in strict Do-Not-Disturb policy — ignore safely
        } catch (_: Exception) {
        }
    }

    private fun commitPartialIfAny() {
        val p = lastPartialText.trim()
        if (p.isNotEmpty()) {
            val prev = committedSegments.lastOrNull().orEmpty()
            if (prev != p && !prev.endsWith(p)) {
                committedSegments.add(p)
            }
            lastPartialText = ""
            _transcript.value = committedSegments.joinToString(" ")
        }
    }

    private fun scheduleSilentRestart(delayMs: Long, forceRecreate: Boolean = false) {
        if (!shouldKeepListening || _isAudioMode.value) return
        if (forceRecreate) {
            try { speechRecognizer?.cancel(); speechRecognizer?.destroy() } catch (_: Exception) {}
            speechRecognizer = null
        }
        if (isRestartPending) return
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
                consecutiveErrors = 0
                _isListening.value = true
                _errorMessage.value = null
            }

            override fun onBeginningOfSpeech() {
                consecutiveErrors = 0
                _isListening.value = true
                _errorMessage.value = null
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.12f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0.14f
            }

            override fun onError(error: Int) {
                _rmsLevel.value = 0.12f
                commitPartialIfAny()

                if (!shouldKeepListening) {
                    _isListening.value = false
                    muteSystemBeeps(false)
                    return
                }

                consecutiveErrors++
                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        shouldKeepListening = false
                        _isListening.value = false
                        muteSystemBeeps(false)
                        _errorMessage.value = "మైక్రోఫోన్ అనుమతి (Permission) అవసరం"
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        _errorMessage.value = "నెట్‌వర్క్ నెమ్మదిగా ఉంది — మళ్ళీ ప్రయత్నిస్తోంది..."
                        scheduleSilentRestart(1200L, forceRecreate = true)
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        scheduleSilentRestart(450L, forceRecreate = true)
                    }
                    else -> {
                        // Silently restart WITHOUT turning off listening state or making a beep!
                        val shouldRecreate = consecutiveErrors >= 2 || error == SpeechRecognizer.ERROR_CLIENT
                        scheduleSilentRestart(if (shouldRecreate) 280L else 120L, forceRecreate = shouldRecreate)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                consecutiveErrors = 0
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                lastPartialText = ""
                if (best.isNotEmpty()) {
                    val prev = committedSegments.lastOrNull().orEmpty()
                    if (prev != best && !prev.endsWith(best)) {
                        committedSegments.add(best)
                        _transcript.value = committedSegments.joinToString(" ")
                    }
                }
                if (shouldKeepListening) {
                    // Immediate seamless silent restart so user can keep speaking continuously
                    scheduleSilentRestart(120L, forceRecreate = false)
                } else {
                    _isListening.value = false
                    muteSystemBeeps(false)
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

    private fun beginSpeechSession() {
        if (!shouldKeepListening) return
        try {
            muteSystemBeeps(true)
            val recognizer = ensureRecognizer()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguage)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 15_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 12_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 120_000L)
            }
            recognizer.startListening(intent)
        } catch (_: Exception) {
            scheduleSilentRestart(500L, forceRecreate = true)
        }
    }
}