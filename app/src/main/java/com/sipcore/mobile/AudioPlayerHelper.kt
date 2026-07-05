package com.sipcore.mobile

import android.media.MediaPlayer

object AudioPlayerHelper {

    private var player: MediaPlayer? = null

    fun play(
        path: String,
        onComplete: (() -> Unit)? = null
    ) {

        stop()

        try {

            player =
                MediaPlayer().apply {

                    setDataSource(path)

                    setOnPreparedListener {
                        it.start()
                    }

                    setOnCompletionListener {

                        stop()

                        onComplete?.invoke()
                    }

                    prepareAsync()
                }

        } catch (ex: Exception) {

            ex.printStackTrace()

            onComplete?.invoke()
        }
    }

    fun stop() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {
        }

        player = null
    }
}