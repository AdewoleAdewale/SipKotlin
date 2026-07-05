package com.sipcore.mobile

import org.pjsip.pjsua2.*

class SipCall(
    account: Account,
    callId: Int,
    private val manager: SipCoreManager,
    private val events: SipEvents
) : Call(account, callId) {

    override fun onCallState(prm: OnCallStateParam?) {
        val ci = info

        when (ci.state) {
            pjsip_inv_state.PJSIP_INV_STATE_CALLING ->
                events.onCallStateChanged("Calling")

            pjsip_inv_state.PJSIP_INV_STATE_EARLY ->
                events.onCallStateChanged("Ringing")

            pjsip_inv_state.PJSIP_INV_STATE_CONFIRMED ->
                events.onCallStateChanged("Connected")

            pjsip_inv_state.PJSIP_INV_STATE_DISCONNECTED ->
                events.onCallStateChanged("Ended")

            else ->
                events.onCallStateChanged(ci.stateText)
        }
    }

    override fun onCallMediaState(prm: OnCallMediaStateParam?) {
        manager.connectAudio(this)
    }
}