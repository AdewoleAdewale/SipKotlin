package com.sipcore.mobile

import android.content.Context
import android.media.AudioManager

object AudioRouteHelper {

    fun setSpeaker(enabled: Boolean) {
        val context = SipCoreAppContext.appContext ?: return

        val audioManager =
            context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = enabled
    }
}