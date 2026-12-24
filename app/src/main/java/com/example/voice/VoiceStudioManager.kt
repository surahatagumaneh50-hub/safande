package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import com.example.models.WritingLanguage
import java.io.File
import java.util.Locale

data class SpeechCapability(
    val isAvailable: Boolean,
    val note: String
)

class VoiceStudioManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null
    private var player: MediaPlayer? = null

    fun initTts(onReady: (Boolean) -> Unit) {
        if (tts != null) {
            onReady(ttsReady)
            return
        }
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                onReady(ttsReady)
            }
        } catch (_: Exception) {
            ttsReady = false
            onReady(false)
        }
    }

    fun checkTtsLanguage(language: WritingLanguage): SpeechCapability {
        if (!ttsReady || tts == null) {
            return SpeechCapability(false, "Text-to-speech engine is initializing or unavailable.")
        }
        val locale = localeFor(language)
        val result = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        return when {
            result >= TextToSpeech.LANG_AVAILABLE -> SpeechCapability(true, "${language.displayName} speech synthesis is available.")
            language == WritingLanguage.SONINKE -> SpeechCapability(
                false,
                "Device TTS does not include a Soninke (snk) voice yet. Reading falls back only when you choose a supported language."
            )
            else -> SpeechCapability(false, "${language.displayName} voice data is not installed on this device.")
        }
    }

    fun checkSttAvailability(language: WritingLanguage): SpeechCapability {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        val available = intent.resolveActivity(context.packageManager) != null
        return when {
            !available -> SpeechCapability(false, "No speech recognition service installed on this device.")
            language == WritingLanguage.SONINKE -> SpeechCapability(
                false,
                "Android speech recognition does not guarantee Soninke (snk) support on this device. Switch to English, French, Spanish, or Arabic for dictation."
            )
            else -> SpeechCapability(true, "${language.displayName} dictation is available via system speech service.")
        }
    }

    fun speak(text: String, language: WritingLanguage, speed: Float): Result<Unit> = runCatching {
        val engine = requireNotNull(tts) { "Text-to-speech is unavailable" }
        require(ttsReady) { "Text-to-speech is still loading" }
        require(text.isNotBlank()) { "Document has no text to read" }
        engine.language = localeFor(language)
        engine.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
        engine.speak(text.take(4000), TextToSpeech.QUEUE_FLUSH, null, "soninke_tts_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun startRecording(): Result<File> = runCatching {
        stopRecording()
        val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
        val file = File(dir, "note_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        currentRecordingFile = file
        file
    }

    fun stopRecording(): File? {
        val file = currentRecordingFile
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            currentRecordingFile = null
            file?.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Exception) {
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            currentRecordingFile = null
            file?.delete()
            null
        }
    }

    fun playAudioFile(path: String, onFinished: () -> Unit): Result<Unit> = runCatching {
        stopAudio()
        val file = File(path)
        require(file.exists()) { "Audio file not found" }
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener {
                onFinished()
                stopAudio()
            }
            prepare()
            start()
        }
    }

    fun stopAudio() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {
        } finally {
            player = null
        }
    }

    fun release() {
        stopSpeaking()
        stopAudio()
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
        ttsReady = false
    }

    companion object {
        fun localeFor(language: WritingLanguage): Locale = when (language) {
            WritingLanguage.SONINKE -> Locale.forLanguageTag("snk")
            WritingLanguage.ENGLISH -> Locale.US
            WritingLanguage.FRENCH -> Locale.FRANCE
            WritingLanguage.SPANISH -> Locale.forLanguageTag("es-ES")
            WritingLanguage.ARABIC -> Locale.forLanguageTag("ar")
        }
    }
}
