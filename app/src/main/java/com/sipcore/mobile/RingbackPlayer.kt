package com.sipcore.mobile

import android.content.Context
import android.media.MediaPlayer

object RingbackPlayer {

    private var mediaPlayer: MediaPlayer? = null

    fun start(context: Context) {

        try {

            stop()

            mediaPlayer = MediaPlayer.create(
                context,
                R.raw.ringback
            )

            mediaPlayer?.isLooping = true
            mediaPlayer?.start()

        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    fun stop() {

        try {

            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null

        } catch (_: Exception) {
        }
    }
}