package com.astra.assistant

import android.content.Context
import android.media.*
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.vosk.android.Model
import com.k2fsa.vosk.android.RecognitionListener
import com.k2fsa.vosk.android.Recognizer
import com.k2fsa.vosk.android.SpeechService
import org.json.JSONObject
import java.io.File

// Голос и слух Астры.
// Слух: офлайн-распознавание Vosk (модель вшита при сборке).
// Голос: живой женский голос "Ирина" (Piper/sherpa-onnx, вшит при сборке),
//       если что-то пойдёт не так - запасной системный голос с женской окраской.
class Speech(private val context: Context) {

    interface Listener {
        fun onWake()            // услышали слово "Астра"
        fun onCommand(text: String)
        fun onSpeakStart()
        fun onSpeakEnd()
    }

    var listener: Listener? = null
    private var vosk: SpeechService? = null
    private var tts: OfflineTts? = null
    private var systemTts: android.speech.tts.TextToSpeech? = null
    private var isSpeaking = false
    private var awake = false

    fun start() {
        initTts()
        initVosk()
    }

    fun shutdown() {
        try { vosk?.stop() } catch (e: Exception) {}
        try { tts?.release() } catch (e: Exception) {}
        try { systemTts?.shutdown() } catch (e: Exception) {}
    }

    fun isBusy(): Boolean = isSpeaking

    // ---------- ГОЛОС ----------

    private fun initTts() {
        try {
            val dir = File(context.filesDir, "piper")
            val model = File(dir, "ru_RU-irina-medium.onnx")
            if (model.exists()) {
                val cfg = OfflineTtsConfig(
                    modelPath = model.absolutePath,
                    tokensPath = File(dir, "tokens.txt").absolutePath,
                    dataDirPath = dir.absolutePath
                )
                tts = OfflineTts(cfg)
                return
            }
        } catch (e: Exception) { tts = null }

        // Запасной план: системный TTS с женской окраской голоса
        systemTts = android.speech.tts.TextToSpeech(context) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                systemTts?.language = java.util.Locale("ru", "RU")
                systemTts?.setPitch(1.45f)
                systemTts?.setSpeechRate(0.95f)
            }
        }
    }

    fun speak(text: String) {
        val clean = text.replace(Regex("[*_#`]+"), "").trim()
        if (clean.isBlank()) return
        val engine = tts
        if (engine != null) {
            isSpeaking = true
            listener?.onSpeakStart()
            pauseListening()
            Thread {
                val audio = engine.generate(clean, 0, 1.0f)
                playPiper(audio)
            }.start()
        } else {
            systemTts?.setOnUtteranceProgressListener(object :
                android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String?) { isSpeaking = true; listener?.onSpeakStart() }
                override fun onDone(id: String?) { isSpeaking = false; listener?.onSpeakEnd() }
                override fun onError(id: String?) { isSpeaking = false; listener?.onSpeakEnd() }
            })
            systemTts?.speak(clean, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "astra")
        }
    }

    private fun playPiper(audio: GeneratedAudio) {
        try {
            val samples = audio.samples
            val track = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(audio.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                samples.size * 4, AudioTrack.MODE_STATIC,
                android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object :
                AudioTrack.PositionNotificationListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    try { track.stop(); track.release() } catch (e: Exception) {}
                    isSpeaking = false
                    listener?.onSpeakEnd()
                    resumeListening()
                }
                override fun onPeriodicNotification(t: AudioTrack?) {}
            })
            track.write(samples, 0, samples.size)
            track.play()
        } catch (e: Exception) {
            isSpeaking = false
            listener?.onSpeakEnd()
            resumeListening()
        }
    }

    // ---------- СЛУХ ----------

    private fun initVosk() {
        try {
            val model = Model("${context.filesDir.absolutePath}/model")
            val rec = Recognizer(model, 16000.0f)
            vosk = SpeechService(rec, 16000.0f)
            vosk?.addListener(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    if (isSpeaking) return
                    val partial = JSONObject(hypothesis ?: return).optString("partial", "")
                    if (!awake && partial.lowercase().contains("астра")) {
                        awake = true
                        listener?.onWake()
                    }
                }
                override fun onPartialResults(hypothesis: String?) {
                    onPartialResult(hypothesis)
                }
                override fun onResult(hypothesis: String?) {
                    val text = JSONObject(hypothesis ?: return).optString("text", "")
                    if (awake && text.isNotBlank()) {
                        awake = false
                        listener?.onCommand(text)
                    }
                }
                override fun onFinalResult(hypothesis: String?) {
                    onResult(hypothesis)
                }
                override fun onError(e: Exception?) {}
                override fun onTimeout() {
                    // после тишины снова слушаем - слово "Астра" можно сказать в любой момент
                    resumeListening()
                }
            })
        } catch (e: Exception) { vosk = null }
    }

    fun pauseListening() {
        try { vosk?.stopListening() } catch (e: Exception) {}
    }

    fun resumeListening() {
        try { if (!isSpeaking) vosk?.startListening() } catch (e: Exception) {}
    }
}
