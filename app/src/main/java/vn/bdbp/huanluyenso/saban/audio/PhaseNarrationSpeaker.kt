package vn.bdbp.huanluyenso.saban.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

class PhaseNarrationSpeaker(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false
    @Volatile
    var isVietnameseSupported = true
        private set

    private val pendingContinuations = ConcurrentHashMap<String, CancellableContinuation<Unit>>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val viLocale = Locale.forLanguageTag("vi-VN")
                val res = engine.setLanguage(viLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    isVietnameseSupported = false
                } else {
                    isVietnameseSupported = true
                    // Chọn giọng Tiếng Việt chuẩn nhất quán (ưu tiên giọng offline chuẩn thay vì ngẫu nhiên theo máy)
                    try {
                        val viVoices = engine.voices?.filter {
                            it.locale.language.equals("vi", ignoreCase = true)
                        }.orEmpty()
                        val preferred = viVoices.firstOrNull {
                            !it.isNetworkConnectionRequired &&
                                (it.name.contains("gft", true) || it.name.contains("vif", true) || it.name.contains("local", true))
                        } ?: viVoices.firstOrNull { !it.isNetworkConnectionRequired }
                            ?: viVoices.firstOrNull()
                        if (preferred != null) {
                            engine.voice = preferred
                        }
                        engine.setPitch(1.0f)
                    } catch (_: Exception) {
                    }
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null) {
                            pendingContinuations.remove(utteranceId)?.let { cont ->
                                if (cont.isActive) cont.resume(Unit)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId != null) {
                            pendingContinuations.remove(utteranceId)?.let { cont ->
                                if (cont.isActive) cont.resume(Unit)
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId != null) {
                            pendingContinuations.remove(utteranceId)?.let { cont ->
                                if (cont.isActive) cont.resume(Unit)
                            }
                        }
                    }
                })
                isReady = true
            }
        }
    }

    suspend fun speakAndWait(text: String, speechRate: Float) {
        val clean = text.trim()
        val engine = tts
        if (!isReady || !isVietnameseSupported || engine == null || clean.isEmpty()) return

        val rate = speechRate.coerceIn(0.6f, 2.0f)
        val estimatedTimeoutMs = ((clean.length * 140L) / rate + 5000L).toLong().coerceAtLeast(6000L)

        withTimeoutOrNull(estimatedTimeoutMs) {
            suspendCancellableCoroutine<Unit> { cont ->
                val utteranceId = UUID.randomUUID().toString()
                pendingContinuations[utteranceId] = cont
                cont.invokeOnCancellation {
                    pendingContinuations.remove(utteranceId)
                    try {
                        engine.stop()
                    } catch (_: Exception) {
                    }
                }
                try {
                    engine.setSpeechRate(rate)
                    val result = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                    if (result == TextToSpeech.ERROR) {
                        pendingContinuations.remove(utteranceId)
                        if (cont.isActive) cont.resume(Unit)
                    }
                } catch (_: Exception) {
                    pendingContinuations.remove(utteranceId)
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
    }

    fun stop() {
        pendingContinuations.values.forEach { cont ->
            if (cont.isActive) cont.resume(Unit)
        }
        pendingContinuations.clear()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }
}
