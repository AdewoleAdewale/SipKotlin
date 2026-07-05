package com.sipcore.mobile

interface SipEvents {
    fun onRegistered()
    fun onRegistrationFailed(reason: String)
    fun onIncomingCall(caller: String)
    fun onCallStateChanged(state: String)
}