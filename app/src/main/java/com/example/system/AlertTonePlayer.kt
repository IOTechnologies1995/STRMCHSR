package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.data.model.AlertToneOption

/**
 * Plays any of the 10 bundled STRMCHSR custom alert tones from res/raw/ for in-app preview.
 */
class AlertTonePlayer(context: Context) {

    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null

    fun previewTone(tone: AlertToneOption) {
        stop()
        val resId = appContext.resources.getIdentifier(
            tone.rawResName,
            "raw",
            appContext.packageName
        )
        if (resId == 0) return

        runCatching {
            val uri = Uri.parse("android.resource://${appContext.packageName}/$resId")
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, uri)
                setOnCompletionListener { player ->
                    runCatching { player.release() }
                    if (mediaPlayer === player) {
                        mediaPlayer = null
                    }
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
