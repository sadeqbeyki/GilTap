package ir.gilan.giltap.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Thin wrapper around the platform speech recognizer. We ask for Persian and
 * prefer the on-device model; if the device has no offline Persian pack the
 * recognizer reports an error and the UI falls back to typing.
 */
class SpeechToText(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    var onPartial: ((String) -> Unit)? = null
    var onFinal: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onStateChange: ((Boolean) -> Unit)? = null

    fun isAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun start() {
        if (listening) return
        val engine = recognizer ?: create().also { recognizer = it }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        listening = true
        onStateChange?.invoke(true)
        runCatching { engine.startListening(intent) }
            .onFailure {
                listening = false
                onStateChange?.invoke(false)
                onError?.invoke("شروع شنیدن ممکن نشد: ${it.message}")
            }
    }

    fun stop() {
        if (!listening) return
        listening = false
        onStateChange?.invoke(false)
        runCatching { recognizer?.stopListening() }
    }

    fun cancel() {
        listening = false
        onStateChange?.invoke(false)
        runCatching { recognizer?.cancel() }
    }

    fun destroy() {
        listening = false
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun create(): SpeechRecognizer {
        val created = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        } else {
            null
        }
        val engine = created ?: SpeechRecognizer.createSpeechRecognizer(context)
        engine.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                listening = false
                onStateChange?.invoke(false)
            }

            override fun onError(error: Int) {
                listening = false
                onStateChange?.invoke(false)
                onError?.invoke(errorMessage(error))
            }

            override fun onResults(results: Bundle?) {
                listening = false
                onStateChange?.invoke(false)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isBlank()) onError?.invoke("چیزی شنیده نشد؛ دوباره تلاش کنید")
                else onFinal?.invoke(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { onPartial?.invoke(it) }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        return engine
    }

    private fun errorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "خطای میکروفون"
        SpeechRecognizer.ERROR_CLIENT -> "شنونده قطع شد"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "اجازهٔ میکروفون داده نشده است"
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "شبکه در دسترس نیست؛ متن را دستی بنویسید"
        SpeechRecognizer.ERROR_NO_MATCH -> "چیزی تشخیص داده نشد؛ دوباره بگویید"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "شنونده مشغول است؛ چند لحظه بعد تلاش کنید"
        SpeechRecognizer.ERROR_SERVER -> "سرویس تشخیص گفتار پاسخ نداد"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "صدایی شنیده نشد"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            "مدل فارسی روی دستگاه نصب نیست؛ در تنظیمات گفتار اندروید دانلود کنید یا دستی بنویسید"
        else -> "تشخیص گفتار ممکن نشد (کد $error)"
    }
}
