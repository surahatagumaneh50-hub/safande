package com.example.keyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import com.example.models.WritingLanguage

object VoiceInputBridge {
    @Volatile
    private var pendingCallback: ((String) -> Unit)? = null

    fun isVoiceInputAvailable(context: Context): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return intent.resolveActivity(context.packageManager) != null
    }

    fun launch(
        context: Context,
        language: WritingLanguage,
        onResult: (String) -> Unit
    ): Boolean {
        if (!isVoiceInputAvailable(context)) {
            return false
        }
        pendingCallback = onResult
        val intent = Intent(context, VoiceInputActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(VoiceInputActivity.EXTRA_LANGUAGE_TAG, when (language) {
                WritingLanguage.FRENCH -> "fr-FR"
                WritingLanguage.SPANISH -> "es-ES"
                WritingLanguage.ARABIC -> "ar"
                else -> "en-US"
            })
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            pendingCallback = null
            false
        }
    }

    internal fun deliverResult(text: String) {
        val cb = pendingCallback
        pendingCallback = null
        cb?.invoke(text)
    }

    internal fun clear() {
        pendingCallback = null
    }
}

class VoiceInputActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val langTag = intent.getStringExtra(EXTRA_LANGUAGE_TAG) ?: "en-US"
        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to type…")
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(recognizerIntent, REQUEST_SPEECH)
        } catch (_: Exception) {
            VoiceInputBridge.clear()
            Toast.makeText(this, "Voice typing is not available on this device", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK) {
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull()?.trim()
            if (!best.isNullOrEmpty()) {
                VoiceInputBridge.deliverResult(best)
            } else {
                VoiceInputBridge.clear()
            }
        } else {
            VoiceInputBridge.clear()
        }
        finish()
    }

    override fun onDestroy() {
        if (isFinishing) {
            VoiceInputBridge.clear()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_LANGUAGE_TAG = "extra_language_tag"
        private const val REQUEST_SPEECH = 7021
    }
}
