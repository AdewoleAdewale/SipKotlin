package com.sipcore.mobile

import org.pjsip.pjsua2.*

data class SipCallerInfo(
    val extension: String,
    val displayName: String
)

class SipCoreManager(
    events: SipEvents
) {
    @Volatile
    private var events: SipEvents = events

    companion object {
        @Volatile
        private var libsLoaded = false

        private val startStopLock = Any()

        @Volatile
        private var starting = false

        @Volatile
        private var started = false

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

    fun updateEventsListener(listener: SipEvents) {
        events = listener
    }

    fun isStartingOrStarted(): Boolean =
        synchronized(startStopLock) {
            starting || started || endpoint != null || account != null
        }

    fun hasActiveSession(): Boolean =
        synchronized(startStopLock) {
            started && endpoint != null && account != null
        }

    private var endpoint: Endpoint? = null
    private var account: SipAccount? = null
    private var activeCall: SipCall? = null
    private var incomingCall: SipCall? = null

    private var extension = ""
    private var password = ""
    private var domain = "4.206.202.181:5083"

    private var muted = false
    private var onHold = false

    private val conferenceCalls = mutableListOf<SipCall>()
    private val conferenceCallMap = mutableMapOf<String, SipCall>()

    fun start(
        extension: String,
        password: String,
        domain: String
    ) {
        val cleanExtension = extension.trim()
        val cleanPassword = password.trim()
        val cleanDomain = domain.trim()

        if (!libsLoaded) {
            events.onRegistrationFailed(
                "Native libraries not loaded for this device architecture"
            )
            return
        }

        if (
            cleanExtension.isBlank() ||
            cleanPassword.isBlank() ||
            cleanDomain.isBlank()
        ) {
            events.onRegistrationFailed(
                "Extension, password, and domain are required"
            )
            return
        }

        var restoreExistingSession = false
        var staleSessionFound = false

        synchronized(startStopLock) {
            when {
                started && endpoint != null && account != null -> {
                    restoreExistingSession = true
                }

                starting -> {
                    println("SIP START SKIPPED: registration already in progress")
                    return
                }

                endpoint != null || account != null -> {
                    staleSessionFound = true
                    starting = true
                    started = false
                }

                else -> {
                    starting = true
                    started = false
                }
            }
        }

        if (restoreExistingSession) {
            println("SIP START: restoring existing SIP session")
            events.onRegistered()
            return
        }

        if (staleSessionFound) {
            println("SIP START: stale SIP session found, cleaning up")

            try {
                account?.delete()
            } catch (cleanupError: Throwable) {
                cleanupError.printStackTrace()
            } finally {
                account = null
            }

            try {
                endpoint?.libDestroy()
            } catch (cleanupError: Throwable) {
                cleanupError.printStackTrace()
            }

            try {
                endpoint?.delete()
            } catch (cleanupError: Throwable) {
                cleanupError.printStackTrace()
            } finally {
                endpoint = null
            }
        }

        this.extension = cleanExtension
        this.password = cleanPassword
        this.domain = cleanDomain

        var newEndpoint: Endpoint? = null
        var newAccount: SipAccount? = null

        try {
            println("SIP START: constructing endpoint")

            newEndpoint = Endpoint()
            newEndpoint.libCreate()

            val epConfig =
                EpConfig().apply {
                    uaConfig.userAgent = "SIPCore Android"
                    uaConfig.maxCalls = 4
                    uaConfig.stunServer.add(
                        "stun.l.google.com:19302"
                    )
                }

            newEndpoint.libInit(epConfig)

            val transportConfig =
                TransportConfig().apply {
                    port = 0
                }

            newEndpoint.transportCreate(
                pjsip_transport_type_e.PJSIP_TRANSPORT_UDP,
                transportConfig
            )

            newEndpoint.libStart()

            val accountConfig =
                AccountConfig().apply {
                    idUri =
                        "sip:$cleanExtension@$cleanDomain"

                    regConfig.registrarUri =
                        "sip:$cleanDomain"

                    sipConfig.authCreds.add(
                        AuthCredInfo(
                            "digest",
                            "*",
                            cleanExtension,
                            0,
                            cleanPassword
                        )
                    )
                }

            newAccount =
                SipAccount(
                    this,
                    events
                )

            newAccount.create(accountConfig)

            endpoint = newEndpoint
            account = newAccount

            synchronized(startStopLock) {
                starting = false
                started = true
            }

            println("SIP START: initialization completed")
        } catch (ex: Throwable) {
            ex.printStackTrace()

            try {
                newAccount?.delete()
            } catch (cleanupError: Throwable) {
                cleanupError.printStackTrace()
            }

            try {
                newEndpoint?.libDestroy()
            } catch (cleanupError: Throwable) {
                cleanupError.printStackTrace()
            }

            try {
                newEndpoint?.delete()
            } catch (cleanupError: Throwable) {
                cleanupError.printStackTrace()
            }

            account = null
            endpoint = null

            synchronized(startStopLock) {
                starting = false
                started = false
            }

            events.onRegistrationFailed(
                ex.message
                    ?.takeIf { it.isNotBlank() }
                    ?: "Unable to initialize SIP"
            )
        }
    }

    fun makeCall(number: String) {

        val acc =
            account
                ?: throw IllegalStateException(
                    "SIP account is unavailable"
                )

        val cleanNumber =
            number
                .trim()
                .removePrefix("sip:")
                .substringBefore("@")
                .substringBefore(";")
                .trim()

        if (cleanNumber.isBlank()) {
            throw IllegalArgumentException(
                "Destination number is empty"
            )
        }

        val cleanDomain =
            domain.trim()

        val sipHost =
            cleanDomain
                .substringBefore(":")
                .trim()

        val sipPort =
            cleanDomain
                .substringAfter(
                    ":",
                    "5083"
                )
                .toIntOrNull()
                ?: 5083

        if (sipHost.isBlank()) {
            throw IllegalStateException(
                "SIP server is unavailable"
            )
        }

        val targetUri =
            "sip:$cleanNumber@$sipHost:$sipPort;transport=udp"

        println("========================================")
        println("SIP OUTBOUND INVITE")
        println("ACCOUNT EXTENSION = $extension")
        println("DESTINATION       = $cleanNumber")
        println("SIP HOST          = $sipHost")
        println("SIP PORT          = $sipPort")
        println("TRANSPORT         = UDP")
        println("TARGET URI        = $targetUri")
        println("ACCOUNT AVAILABLE = true")
        println("========================================")

        try {

            val call =
                SipCall(
                    acc,
                    -1,
                    this,
                    events
                )

            activeCall = call

            conferenceCalls.clear()
            conferenceCalls.add(call)

            val prm =
                CallOpParam(true).apply {
                    opt.audioCount = 1
                    opt.videoCount = 0
                }

            println(
                "SIP: calling makeCall($targetUri)"
            )

            call.makeCall(
                targetUri,
                prm
            )

            println(
                "SIP: makeCall returned successfully"
            )

            events.onCallStateChanged(
                "Calling $cleanNumber"
            )

        } catch (ex: Throwable) {

            println(
                "SIP OUTBOUND INVITE FAILED"
            )

            println(
                "TYPE=${ex::class.java.name}"
            )

            println(
                "MESSAGE=${ex.message}"
            )

            ex.printStackTrace()

            activeCall = null
            conferenceCalls.clear()

            throw ex
        }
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
        synchronized(startStopLock) {
            if (
                !starting &&
                !started &&
                endpoint == null
            ) {
                println(
                    "SIP STOP SKIPPED: already stopped"
                )
                return
            }

            starting = false
            started = false
        }

        try {
            conferenceCalls.clear()
            conferenceCallMap.clear()

            activeCall = null
            incomingCall = null

            try {
                account?.delete()
            } catch (ex: Throwable) {
                ex.printStackTrace()
            }

            account = null

            try {
                endpoint?.libDestroy()
            } catch (ex: Throwable) {
                ex.printStackTrace()
            }

            try {
                endpoint?.delete()
            } catch (ex: Throwable) {
                ex.printStackTrace()
            }

            endpoint = null

            println(
                "SIP STOP: completed"
            )
        } finally {
            synchronized(startStopLock) {
                starting = false
                started = false
            }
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

    fun ensureStartedFromPush(
        @Suppress("UNUSED_PARAMETER")
        context: android.content.Context
    ) {
        try {
            if (isStartingOrStarted()) {
                println(
                    "PUSH WAKE: SIP already running or starting"
                )
                return
            }

            if (
                extension.isBlank() ||
                password.isBlank() ||
                domain.isBlank()
            ) {
                println(
                    "PUSH WAKE: missing SIP credentials"
                )
                return
            }

            start(
                extension = extension,
                password = password,
                domain = domain
            )

            println(
                "PUSH WAKE: SIP start requested"
            )
        } catch (ex: Throwable) {
            ex.printStackTrace()

            events.onRegistrationFailed(
                "Push SIP restart failed"
            )
        }
    }
}