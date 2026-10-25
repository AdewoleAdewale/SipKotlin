package com.sipcore.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sipcore.mobile.ui.theme.SIPCoreTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class IncomingCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val caller = intent.getStringExtra("caller")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "Unknown"

        setContent {
            var callerLabel by remember(caller) { mutableStateOf(caller) }

            LaunchedEffect(caller) {
                val savedName = withContext(Dispatchers.IO) {
                    PhonebookNameResolver.findNameOnDevice(
                        this@IncomingCallActivity,
                        caller
                    )
                }
                if (savedName != null) {
                    callerLabel = PhonebookNameResolver.formatName(savedName, caller)
                }
            }

            SIPCoreTheme {
                IncomingCallScreen(
                    state = SipUiState(
                        caller = callerLabel,
                        activeNumber = callerLabel,
                        status = "Incoming call",
                        currentScreen = Screen.IncomingCall
                    ),
                    onAnswer = {
                        NotificationHelper.stopRingtone()
                        NotificationHelper.cancelIncomingCall(this@IncomingCallActivity)

                        SipCoreHolder.isCallActive = true
                        SipCoreHolder.activeNumber = callerLabel
                        SipCoreHolder.callStatus = "Connecting..."

                        SipCoreHolder.manager?.answerCall()

                        val mainIntent = Intent(
                            this@IncomingCallActivity,
                            MainActivity::class.java
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra("openActiveCall", true)
                            putExtra("caller", caller)
                            putExtra("callerDisplayName", callerLabel)
                        }

                        startActivity(mainIntent)
                        finish()
                    },
                    onReject = {
                        NotificationHelper.stopRingtone()
                        NotificationHelper.cancelIncomingCall(this@IncomingCallActivity)

                        SipCoreHolder.isCallActive = false
                        SipCoreHolder.activeNumber = ""
                        SipCoreHolder.callStatus = ""

                        SipCoreHolder.manager?.rejectCall()

                        val mainIntent = Intent(
                            this@IncomingCallActivity,
                            MainActivity::class.java
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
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
