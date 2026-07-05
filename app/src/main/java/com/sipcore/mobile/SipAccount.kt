package com.sipcore.mobile

import org.pjsip.pjsua2.*

class SipAccount(
    private val manager: SipCoreManager,
    private val events: SipEvents
) : Account() {

    override fun onRegState(prm: OnRegStateParam?) {
        if (prm?.code == pjsip_status_code.PJSIP_SC_OK) {
            events.onRegistered()
        } else {
            events.onRegistrationFailed(prm?.reason ?: "Registration failed")
        }
    }

    override fun onIncomingCall(prm: OnIncomingCallParam?) {
        val call = SipCall(this, prm?.callId ?: -1, manager, events)
        manager.setIncomingCall(call)

        val info = call.info
        val caller = extractExtension(info.remoteUri)

        events.onIncomingCall(caller)
    }

    override fun onInstantMessage(prm: OnInstantMessageParam?) {
        val fromUri = prm?.fromUri ?: ""
        val body = prm?.msgBody ?: ""

        val from = extractExtension(fromUri)

    }

    private fun extractExtension(uri: String): String {
        return try {
            uri.substringAfter("sip:")
                .substringBefore("@")
                .substringBefore(";")
        } catch (_: Exception) {
            uri
        }
    }
}