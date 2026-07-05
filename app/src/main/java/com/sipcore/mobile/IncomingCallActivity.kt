package com.sipcore.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sipcore.mobile.ui.theme.SIPCoreTheme

class IncomingCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val caller =
            intent.getStringExtra("caller") ?: "Unknown"

        setContent {
            SIPCoreTheme {
                IncomingCallScreen(
                    state = SipUiState(
                        caller = caller,
                        activeNumber = caller,
                        status = "Incoming call",
                        currentScreen = Screen.IncomingCall
                    ),

                    onAnswer = {
                        NotificationHelper.stopRingtone()
                        NotificationHelper.cancelIncomingCall(this)

                        SipCoreHolder.isCallActive = true
                        SipCoreHolder.activeNumber = caller
                        SipCoreHolder.callStatus = "Connecting..."

                        SipCoreHolder.manager?.answerCall()

                        val mainIntent =
                            Intent(this, MainActivity::class.java).apply {
                                flags =
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP

                                putExtra("openActiveCall", true)
                                putExtra("caller", caller)
                            }

                        startActivity(mainIntent)
                        finish()
                    },

                    onReject = {
                        NotificationHelper.stopRingtone()
                        NotificationHelper.cancelIncomingCall(this)

                        SipCoreHolder.isCallActive = false
                        SipCoreHolder.activeNumber = ""
                        SipCoreHolder.callStatus = ""

                        SipCoreHolder.manager?.rejectCall()

                        val mainIntent =
                            Intent(this, MainActivity::class.java).apply {
                                flags =
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP

                                putExtra("callRejected", true)
                                putExtra("caller", caller)
                            }

                        startActivity(mainIntent)
                        finish()
                    }
                )
            }
        }
    }
}