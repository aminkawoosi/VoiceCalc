
package com.oncillaai.tinyava.engine

import android.content.Context
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.IOException

class VoskSpeechRecognizer(
    context: Context,
    private val listener: Listener
) {

    interface Listener {
        fun onReady()
        fun onPartialText(text: String)
        fun onText(text: String)
        fun onError(message: String)
    }

    private val appContext = context.applicationContext

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null

    @Volatile
    private var lastDeliveredText = ""

    fun initialize() {
        StorageService.unpack(
            appContext,
            "vosk-model-small-fa-0.42",
            "vosk-model",
            object : StorageService.Callback<Model> {
                override fun onComplete(result: Model) {
                    model = result
                    listener.onReady()
                }
            },
            object : StorageService.Callback<IOException> {
                override fun onComplete(result: IOException) {
                    listener.onError(
                        "خطا در بارگذاری مدل فارسی: ${result.message}"
                    )
                }
            }
        )
    }

    @Synchronized
    fun startListening() {
        val loadedModel = model

        if (loadedModel == null) {
            listener.onError("مدل گفتار هنوز آماده نیست.")
            return
        }

        try {
            stopListening()

            lastDeliveredText = ""

            val newRecognizer = Recognizer(loadedModel, 16000.0f)
            recognizer = newRecognizer

            val service = SpeechService(newRecognizer, 16000.0f)
            speechService = service

            service.startListening(object : RecognitionListener {

                override fun onPartialResult(hypothesis: String) {
                    sendPartialText(hypothesis)
                }

                override fun onResult(hypothesis: String) {
                    sendText(hypothesis)
                }

                override fun onFinalResult(hypothesis: String) {
                    sendFinalText(hypothesis)
                }

                override fun onError(exception: Exception) {
                    listener.onError(
                        "خطای تشخیص صدا: ${exception.message}"
                    )
                }

                override fun onTimeout() {
                }
            })

        } catch (e: Exception) {
            listener.onError(
                "شروع تشخیص گفتار ناموفق بود: ${e.message}"
            )
        }
    }

    private fun sendPartialText(hypothesis: String) {
        try {
            val text = JSONObject(hypothesis).optString("partial")

            if (text.isNotBlank()) {
                listener.onPartialText(text)
            }
        } catch (_: Exception) {
        }
    }

    private fun sendText(hypothesis: String) {
        try {
            val text = JSONObject(hypothesis).optString("text").trim()

            if (text.isNotBlank()) {
                lastDeliveredText = text
                listener.onText(text)
            }
        } catch (_: Exception) {
        }
    }

    private fun sendFinalText(hypothesis: String) {
        try {
            val text = JSONObject(hypothesis).optString("text").trim()

            if (text.isNotBlank() && text != lastDeliveredText) {
                lastDeliveredText = text
                listener.onText(text)
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    fun stopListening() {
        try {
            speechService?.stop()
            speechService?.shutdown()
        } catch (_: Exception) {
        }

        speechService = null

        try {
            recognizer?.close()
        } catch (_: Exception) {
        }

        recognizer = null
    }

    fun release() {
        stopListening()

        try {
            model?.close()
        } catch (_: Exception) {
        }

        model = null
    }
}
