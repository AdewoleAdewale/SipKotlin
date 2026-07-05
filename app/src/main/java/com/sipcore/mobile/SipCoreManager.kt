package com.sipcore.mobile

import org.pjsip.pjsua2.*

data class SipCallerInfo(
    val extension: String,
    val displayName: String
)

class SipCoreManager(
    private val events: SipEvents
) {
    companion object {
        private var libsLoaded = false

        init {
            try {
                System.loadLibrary("c++_shared")
                System.loadLibrary("pjsua2")
                libsLoaded = true
            } catch (e: UnsatisfiedLinkError) {
                System.err.println("Native libraries failed to load: $e")
            }
        }
    }

    private var endpoint: Endpoint? = null
    private var account: SipAccount? = null
    private var activeCall: SipCall? = null
    private var incomingCall: SipCall? = null

    private var extension = ""
    private var password = ""
    private var domain = "4.206.202.181"

    private var muted = false
    private var onHold = false

    private val conferenceCalls = mutableListOf<SipCall>()
    private val conferenceCallMap = mutableMapOf<String, SipCall>()

    fun start(extension: String, password: String, domain: String) {
        if (!libsLoaded) {
            events.onRegistrationFailed("Native libraries not loaded for this device architecture")
            return
        }

        this.extension = extension
        this.password = password
        this.domain = domain

        endpoint = Endpoint()
        endpoint!!.libCreate()

        val epConfig = EpConfig()
        epConfig.uaConfig.userAgent = "SIPCore Android"
        epConfig.uaConfig.maxCalls = 4
        epConfig.uaConfig.stunServer.add("stun.l.google.com:19302")

        endpoint!!.libInit(epConfig)

        val transportConfig = TransportConfig()
        transportConfig.port = 5060

        endpoint!!.transportCreate(
            pjsip_transport_type_e.PJSIP_TRANSPORT_UDP,
            transportConfig
        )

        endpoint!!.libStart()

        val accConfig = AccountConfig()
        accConfig.idUri = "sip:$extension@$domain"
        accConfig.regConfig.registrarUri = "sip:$domain"

        val cred = AuthCredInfo(
            "digest",
            "*",
            extension,
            0,
            password
        )

        accConfig.sipConfig.authCreds.add(cred)

        account = SipAccount(this, events)
        account!!.create(accConfig)
    }

    fun makeCall(number: String) {
        val acc = account ?: return

        activeCall = SipCall(acc, -1, this, events)
        conferenceCalls.clear()
        conferenceCalls.add(activeCall!!)

        val prm = CallOpParam(true)
        prm.opt.audioCount = 1
        prm.opt.videoCount = 0

        activeCall!!.makeCall("sip:$number@$domain", prm)
        events.onCallStateChanged("Calling $number")
    }

    fun setIncomingCall(call: SipCall) {

        incomingCall = call
        activeCall = call

        if (!conferenceCalls.contains(call)) {
            conferenceCalls.clear()
            conferenceCalls.add(call)
        }
    }

    fun getCallerInfo(call: SipCall): SipCallerInfo {
        return try {
            val info = call.info

            val remoteUri = info.remoteUri ?: ""
            val remoteContact = info.remoteContact ?: ""

            val source =
                if (remoteContact.isNotBlank())
                    remoteContact
                else
                    remoteUri

            val displayName = extractDisplayName(source)
            val ext = extractExtension(source.ifBlank { remoteUri })

            SipCallerInfo(
                extension = ext,
                displayName = displayName.ifBlank { ext }
            )

        } catch (ex: Exception) {
            ex.printStackTrace()

            SipCallerInfo(
                extension = "Unknown",
                displayName = "Unknown Caller"
            )
        }
    }

    private fun extractDisplayName(value: String): String {
        return try {
            val beforeSip = value.substringBefore("<").trim()

            beforeSip
                .replace("\"", "")
                .replace("'", "")
                .trim()
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractExtension(value: String): String {
        return try {
            value.substringAfter("sip:")
                .substringBefore("@")
                .substringBefore(";")
                .substringBefore(">")
                .replace("\"", "")
                .trim()
        } catch (_: Exception) {
            value
        }
    }

    fun addConferenceParticipant(number: String) {
        try {
            val acc = account ?: return
            val cleanNumber = number.trim()

            if (cleanNumber.isBlank())
                return

            val newCall = SipCall(acc, -1, this, events)

            val prm = CallOpParam(true)
            prm.opt.audioCount = 1
            prm.opt.videoCount = 0

            conferenceCallMap[cleanNumber] = newCall
            conferenceCalls.add(newCall)

            newCall.makeCall("sip:$cleanNumber@$domain", prm)

            events.onCallStateChanged("Adding $cleanNumber to conference")

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Conference failed")
        }
    }

    fun hangupConferenceParticipant(number: String) {
        try {
            val cleanNumber = number.trim()

            val call = conferenceCallMap[cleanNumber] ?: return

            val prm = CallOpParam()
            prm.statusCode = pjsip_status_code.PJSIP_SC_OK

            call.hangup(prm)

            conferenceCalls.remove(call)
            conferenceCallMap.remove(cleanNumber)

            events.onCallStateChanged("Removed $cleanNumber from conference")

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Remove participant failed")
        }
    }

    private fun bridgeConferenceAudio() {
        try {
            val activeAudioMedias = mutableListOf<AudioMedia>()

            conferenceCalls.forEach { call ->
                val ci = call.info

                for (i in 0 until ci.media.size) {
                    val mediaInfo = ci.media[i]

                    if (
                        mediaInfo.type == pjmedia_type.PJMEDIA_TYPE_AUDIO &&
                        mediaInfo.status == pjsua_call_media_status.PJSUA_CALL_MEDIA_ACTIVE
                    ) {
                        val media = call.getMedia(i.toLong())
                        val audioMedia = AudioMedia.typecastFromMedia(media)
                        activeAudioMedias.add(audioMedia)
                    }
                }
            }

            val ep = endpoint ?: return
            val adm = ep.audDevManager()

            activeAudioMedias.forEach { media ->
                media.startTransmit(adm.playbackDevMedia)
                adm.captureDevMedia.startTransmit(media)
            }

            for (i in activeAudioMedias.indices) {
                for (j in activeAudioMedias.indices) {
                    if (i != j) {
                        activeAudioMedias[i].startTransmit(activeAudioMedias[j])
                    }
                }
            }

            events.onCallStateChanged("Conference connected")

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Conference audio failed")
        }
    }

    fun answerCall() {

        val call = incomingCall ?: activeCall ?: return

        val prm = CallOpParam()
        prm.statusCode = pjsip_status_code.PJSIP_SC_OK

        call.answer(prm)

        incomingCall = null

        events.onCallStateChanged("Connected")
    }

    fun rejectCall() {

        try {

            val call = incomingCall ?: activeCall ?: return

            val prm = CallOpParam()

            prm.statusCode =
                pjsip_status_code.PJSIP_SC_DECLINE

            call.hangup(prm)

            incomingCall = null

        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        events.onCallStateChanged("Ended")
    }

    fun hangup() {

        try {

            conferenceCalls.forEach { call ->

                try {

                    val ci = call.info

                    val prm = CallOpParam()

                    prm.statusCode =
                        when (ci.state) {

                            pjsip_inv_state.PJSIP_INV_STATE_INCOMING,
                            pjsip_inv_state.PJSIP_INV_STATE_EARLY,
                            pjsip_inv_state.PJSIP_INV_STATE_CALLING,
                            pjsip_inv_state.PJSIP_INV_STATE_CONNECTING -> {

                                // Reject unanswered call
                                pjsip_status_code.PJSIP_SC_DECLINE
                            }

                            else -> {

                                // Properly hang up connected/voicemail call
                                pjsip_status_code.PJSIP_SC_OK
                            }
                        }

                    call.hangup(prm)

                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }

            conferenceCalls.clear()
            activeCall = null

        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        events.onCallStateChanged("Ended")
    }

    fun mute(enabled: Boolean) {
        try {
            val ep = endpoint ?: return
            val adm = ep.audDevManager()

            conferenceCalls.forEach { call ->
                val ci = call.info

                for (i in 0 until ci.media.size) {
                    val mediaInfo = ci.media[i]

                    if (
                        mediaInfo.type == pjmedia_type.PJMEDIA_TYPE_AUDIO &&
                        mediaInfo.status == pjsua_call_media_status.PJSUA_CALL_MEDIA_ACTIVE
                    ) {
                        val media = call.getMedia(i.toLong())
                        val audioMedia = AudioMedia.typecastFromMedia(media)

                        if (enabled) {
                            adm.captureDevMedia.stopTransmit(audioMedia)
                        } else {
                            adm.captureDevMedia.startTransmit(audioMedia)
                        }
                    }
                }
            }

            muted = enabled

            events.onCallStateChanged(
                if (enabled)
                    "Muted"
                else
                    "Connected"
            )

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Mute failed")
        }
    }

    fun hold(enabled: Boolean) {
        try {
            val callsSnapshot = conferenceCalls.toList()

            callsSnapshot.forEach { call ->
                try {
                    if (enabled) {
                        call.setHold(CallOpParam(true))
                    } else {
                        val prm = CallOpParam(true)
                        prm.opt.audioCount = 1
                        prm.opt.videoCount = 0

                        call.reinvite(prm)
                    }
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }

            onHold = enabled

            if (!enabled) {
                reconnectAudio()
            }

            events.onCallStateChanged(
                if (enabled) "On Hold" else "Connected"
            )

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Hold failed")
        }
    }

    fun speaker(enabled: Boolean) {
        try {
            AudioRouteHelper.setSpeaker(enabled)
            events.onCallStateChanged(if (enabled) "Speaker On" else "Connected")
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    fun connectAudio(call: SipCall) {
        try {
            val ci = call.info

            for (i in 0 until ci.media.size) {
                val mediaInfo = ci.media[i]

                if (
                    mediaInfo.type == pjmedia_type.PJMEDIA_TYPE_AUDIO &&
                    mediaInfo.status == pjsua_call_media_status.PJSUA_CALL_MEDIA_ACTIVE
                ) {
                    val media = call.getMedia(i.toLong())
                    val audioMedia = AudioMedia.typecastFromMedia(media)

                    val adm = endpoint!!.audDevManager()

                    audioMedia.startTransmit(adm.playbackDevMedia)
                    adm.captureDevMedia.startTransmit(audioMedia)
                }
            }

            if (conferenceCalls.size > 1) {
                bridgeConferenceAudio()
            }

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Audio connection failed")
        }
    }

    fun sendTyping(to: String) {
        //sendMessage(to, "__typing__")
    }
    fun reconnectAudio() {
        try {
            val callsSnapshot = conferenceCalls.toList()

            callsSnapshot.forEach { call ->
                try {
                    connectAudio(call)
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }

            if (callsSnapshot.size > 1) {
                bridgeConferenceAudio()
            }

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Audio reconnect failed")
        }
    }
    fun rejectIncomingCallBusy() {

        try {

            val call = incomingCall ?: return

            val prm = CallOpParam()

            prm.statusCode =
                pjsip_status_code.PJSIP_SC_BUSY_HERE

            call.hangup(prm)

            incomingCall = null

        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    fun sendMessage(to: String, text: String) {
        try {
            val acc = account ?: return

            val cleanTo = to.trim()
            val cleanText = text.trim()

            if (cleanTo.isBlank() || cleanText.isBlank())
                return

            val buddy = Buddy()
            val cfg = BuddyConfig()
            cfg.uri = "sip:$cleanTo@$domain"

            buddy.create(acc, cfg)

            val prm = SendInstantMessageParam()
            prm.content = cleanText
            prm.contentType = "text/plain"

            buddy.sendInstantMessage(prm)

            buddy.delete()

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("Message failed")
        }
    }

    fun stop() {
        try {
            account?.delete()
            account = null

            endpoint?.libDestroy()
            endpoint = null
        } catch (_: Exception) {
        }
    }

    fun sendDtmf(digit: String) {
        try {
            val cleanDigit = digit.trim()

            if (cleanDigit.isBlank()) {
                return
            }

            val calls =
                if (conferenceCalls.isNotEmpty()) {
                    conferenceCalls.toList()
                } else {
                    listOfNotNull(activeCall)
                }

            calls.forEach { call ->
                try {
                    call.dialDtmf(cleanDigit)
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onCallStateChanged("DTMF failed")
        }
    }

    fun ensureStartedFromPush(context: android.content.Context) {
        try {
            if (account != null && endpoint != null) {
                println("PUSH WAKE: SIP already running")
                return
            }

            if (extension.isBlank() || password.isBlank() || domain.isBlank()) {
                println("PUSH WAKE: missing SIP credentials")
                return
            }

            start(
                extension = extension,
                password = password,
                domain = domain
            )

            println("PUSH WAKE: SIP restarted from push")

        } catch (ex: Exception) {
            ex.printStackTrace()
            events.onRegistrationFailed("Push SIP restart failed")
        }
    }
}