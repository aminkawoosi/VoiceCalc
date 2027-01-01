
package com.oncillaai.tinyava.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.oncillaai.tinyava.data.SettingsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TinyAvaSpeaker(context: Context) {

    private val appContext = context.applicationContext
    private val engine = TinyAvaEngine.getInstance(appContext)

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )

    @Volatile
    private var currentTrack: AudioTrack? = null

    @Volatile
    private var stopped = false

    fun speak(text: String) {
        if (text.isBlank()) return

        stopped = false

        scope.launch {
            try {
                val audio = engine.synthesizeSentence(
                    rawSentence = text,
                    settings = SettingsState()
                )

                if (audio.isEmpty() || stopped) return@launch

                withContext(Dispatchers.Main) {
                    if (!stopped) playAudio(audio)
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "TinyAvaSpeaker",
                    "Speech synthesis failed",
                    e
                )
            }
        }
    }

    private fun playAudio(samples: FloatArray) {
        stopTrack()

        val minBuffer = AudioTrack.getMinBufferSize(
            TinyAvaEngine.SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minBuffer <= 0) return

        val pcm = engine.floatToPcm16Bytes(samples)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(TinyAvaEngine.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(
                maxOf(minBuffer, pcm.size)
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        currentTrack = track

        val written = track.write(
            pcm,
            0,
            pcm.size
        )

        if (written > 0 && !stopped) {
            track.play()
        } else {
            stopTrack()
        }
    }

    fun stop() {
        stopped = true
        stopTrack()
    }

    private fun stopTrack() {
        try {
            currentTrack?.let {
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: Exception) {
        }

        currentTrack = null
    }

    fun release() {
        stop()
        scope.cancel()
    }
}

