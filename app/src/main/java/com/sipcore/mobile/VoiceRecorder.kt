package com.sipcore.mobile

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorder(
    private val context: Context
) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun start(): File {
        val file = File(
            context.cacheDir,
            "voice_${System.currentTimeMillis()}.m4a"
        )

        outputFile = file

        recorder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

        recorder?.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }

        return file
    }

    fun stop(): File? {
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            outputFile
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    fun cancel() {
        try {
            recorder?.stop()
            recorder?.release()
        } catch (_: Exception) {
        }

        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}