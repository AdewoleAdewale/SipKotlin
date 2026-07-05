package com.sipcore.mobile

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object SipPushWakeHandler {

    fun wakeAndRegister(context: Context) {
        startSipForegroundService(context)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                println("PUSH WAKE: starting SIP from push")

                /*
                 Replace these with your real SIP manager methods if named differently.

                 Expected behavior:
                 1. Load saved extension/password/domain
                 2. Start SIP stack if stopped
                 3. Re-register SIP account
                 4. Keep SIP ready for incoming INVITE / MESSAGE
                */

                SipCoreHolder.manager?.ensureStartedFromPush(context)

                println("PUSH WAKE: SIP register requested")

            } catch (ex: Exception) {
                println("PUSH WAKE: SIP register failed")
                ex.printStackTrace()
            }
        }
    }

    private fun startSipForegroundService(context: Context) {
        try {
            val intent = Intent(context, SipForegroundService::class.java)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }
}