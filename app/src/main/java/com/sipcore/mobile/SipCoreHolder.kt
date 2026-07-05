package com.sipcore.mobile

object SipCoreHolder {
    var manager: SipCoreManager? = null

    var isCallActive: Boolean = false
    var activeNumber: String = ""
    var callStatus: String = ""
}