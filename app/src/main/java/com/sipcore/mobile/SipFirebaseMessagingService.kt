package com.sipcore.mobile

import android.Manifest
import android.os.Build
import android.content.Intent
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

class SipFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        println("FCM SERVICE: new token = $token")

        SipCoreTokenStore.saveToken(
            context = this,
            token = token
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        println("FCM SERVICE: message received")
        println("FCM SERVICE DATA: ${message.data}")

        SipPushWakeHandler.wakeAndRegister(this)

        when (message.data["type"] ?: "") {
            "incoming_call" -> {
                handleIncomingCallPush(message)
            }

            "message",
            "incoming_message",
            "chat_reaction",
            "chat_delete",
            "chat_read",
            "chat_delivered" -> {
                handleIncomingMessagePush(message)
            }

            "meeting_invite",
            "meeting_started",
            "meeting_updated",
            "meeting_cancelled",
            "meeting_ended" -> {
                handleMeetingPush(message)
            }

            "work_task_created",
            "work_task_updated",
            "work_task_comment",
            "work_task_completed",
            "work_task_attachment",
            "work_task_checklist_updated",
            "work_task_approved",
            "work_task_rejected",
            "work_task_escalated",
            "work_task_watcher_added",
            "work_task_overdue",
            "work_task_recurring_created",
            "work_task_approval_requested" -> {
                handleWorkDeskPush(message)
            }

            else -> {
                println("FCM SERVICE: unknown type ${message.data["type"]}")
            }
        }
    }

    private fun handleIncomingCallPush(message: RemoteMessage) {
        val caller =
            message.data["caller"]
                ?: message.data["from"]
                ?: "Unknown"

        println("FCM SERVICE: incoming call push from $caller")
        println("FCM SERVICE: SIP re-register requested, waiting for real SIP INVITE")
    }

    @RequiresApi(Build.VERSION_CODES.O)
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun handleIncomingMessagePush(message: RemoteMessage) {
        val pushType =
            message.data["type"] ?: "message"

        val senderExtension = cleanExtension(
            message.data["senderExtension"]
                ?: message.data["sender"]
                ?: message.data["from"]
                ?: ""
        )

        val senderDisplay =
            message.data["senderDisplay"]
                ?: message.data["sender"]
                ?: senderExtension

        val destination = cleanExtension(
            message.data["destination"] ?: ""
        )

        val body = message.data["body"] ?: ""

        val preview =
            message.data["preview"]
                ?: cleanMessagePreview(body)

        val myExtension = getLoggedInExtension()

        println("FCM SERVICE: push type = $pushType")
        println("FCM SERVICE: message/update push from $senderExtension to $destination")
        println("FCM SERVICE: logged in extension = $myExtension")

        if (senderExtension.isBlank()) {
            println("FCM SERVICE: skipped blank sender")
            return
        }

        if (
            myExtension.isNotBlank() &&
            destination.isNotBlank() &&
            destination != myExtension
        ) {
            println("FCM SERVICE: skipped message not meant for this extension")
            return
        }

        /*
         For normal incoming messages, skip own outgoing notification.
         For chat updates, do not skip automatically because delete/reaction/read/delivered
         can affect an existing local row and must be synced.
        */
        if (
            (pushType == "message" || pushType == "incoming_message") &&
            myExtension.isNotBlank() &&
            senderExtension == myExtension
        ) {
            println("FCM SERVICE: skipped own outgoing message notification")
            return
        }

        if (
            (pushType == "message" || pushType == "incoming_message") &&
            isSystemMessage(body)
        ) {
            println("FCM SERVICE: skipped system/status message")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            syncConversationFromMiddleware(
                myExtension = myExtension,
                otherExtension = senderExtension
            )

            /*
             * Room has now been synchronized. Tell a running MainActivity to
             * re-read this conversation immediately instead of waiting for the
             * fallback polling interval.
             */
            sendBroadcast(
                Intent(
                    "com.sipcore.mobile.CHAT_UPDATED"
                ).apply {
                    setPackage(packageName)
                    putExtra(
                        "extension",
                        senderExtension
                    )
                    putExtra(
                        "pushType",
                        pushType
                    )
                }
            )

            if (
                pushType == "message" ||
                pushType == "incoming_message"
            ) {
                NotificationHelper.showMessage(
                    context = this@SipFirebaseMessagingService,
                    from = senderDisplay,
                    body = preview
                )
            } else {
                println("FCM SERVICE: silent chat update synced: $pushType")
            }
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun handleMeetingPush(message: RemoteMessage) {

        val title =
            message.data["title"] ?: "SIPCore Meeting"

        val body =
            message.data["body"] ?: "Meeting invitation"

        val meetingId =
            message.data["meetingId"] ?: ""

        val companyId =
            message.data["companyId"] ?: ""

        val conferenceNumber =
            message.data["conferenceNumber"] ?: ""

        NotificationHelper.showMeeting(
            context = this,
            title = title,
            body = body,
            meetingId = meetingId,
            companyId = companyId,
            conferenceNumber = conferenceNumber
        )
    }
    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun syncConversationFromMiddleware(
        myExtension: String,
        otherExtension: String
    ) {
        val me = cleanExtension(myExtension)
        val other = cleanExtension(otherExtension)

        if (me.isBlank() || other.isBlank()) {
            println("FCM SERVICE: sync skipped, missing me/other")
            return
        }

        try {
            val dao =
                SipCoreDatabase
                    .getDatabase(applicationContext)
                    .dao()

            val response =
                ApiClient.api.getConversation(
                    userA = me,
                    userB = other,
                    recentDays = 3,
                    take = 100
                )

            if (!response.success) {
                throw IllegalStateException(
                    response.message.ifBlank {
                        "Unable to synchronize conversation."
                    }
                )
            }

            val remoteMessages: List<RemoteChatMessage> =
                response.items

            for (remote: RemoteChatMessage in remoteMessages) {
                val sender =
                    cleanExtension(remote.senderExtension)

                val receiver =
                    cleanExtension(remote.receiverExtension)

                val conversationExtension =
                    if (sender == me) {
                        receiver
                    } else {
                        sender
                    }

                if (conversationExtension.isBlank()) {
                    continue
                }

                val remoteMessageId =
                    remote.messageId.ifBlank {
                        UUID.randomUUID().toString()
                    }

                val existing =
                    dao.getMessageByMessageId(remoteMessageId)

                if (existing == null) {
                    dao.insertMessage(
                        ChatMessageEntity(
                            messageId = remoteMessageId,
                            conversationId = conversationExtension,
                            sender = sender,
                            body = cleanMessagePreview(remote.body),
                            isMine = sender == me,
                            sentAt = parseRemoteTime(remote.sentAt),
                            status = remote.status.ifBlank {
                                if (sender == me) {
                                    "Sent"
                                } else {
                                    "Received"
                                }
                            },
                            isDeleted = remote.isDeleted,
                            reaction = remote.reaction,
                            replyToId = remote.replyToId,
                            replyPreview = remote.replyPreview
                        )
                    )
                } else {
                    dao.updateMessageFromMiddleware(
                        messageId = remoteMessageId,
                        body = cleanMessagePreview(remote.body),
                        status = remote.status.ifBlank { existing.status },
                        isDeleted = remote.isDeleted,
                        reaction = remote.reaction,
                        replyToId = remote.replyToId,
                        replyPreview = remote.replyPreview
                    )
                }
            }

            val latest =
                remoteMessages.maxByOrNull {
                    parseRemoteTime(it.sentAt)
                }

            if (latest != null) {
                val existingConversation =
                    dao.getConversationByExtension(other)

                val unread =
                    remoteMessages.count { remote ->
                        cleanExtension(
                            remote.receiverExtension
                        ) == me &&
                                !remote.status.equals(
                                    "Read",
                                    ignoreCase = true
                                ) &&
                                !remote.isDeleted
                    }

                dao.saveConversation(
                    ConversationEntity(
                        extension = other,
                        lastMessage = cleanMessagePreview(latest.body),
                        lastMessageAt = parseRemoteTime(latest.sentAt),
                        unreadCount = unread
                    )
                )
            }

            println("FCM SERVICE: middleware conversation synced for $other")

        } catch (ex: Exception) {
            println("FCM SERVICE: middleware sync failed")
            println("TYPE = ${ex::class.java.name}")
            println("MESSAGE = ${ex.message}")
            ex.printStackTrace()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun parseRemoteTime(value: String): Long {
        return runCatching {
            Instant.parse(value).toEpochMilli()
        }.getOrElse {
            System.currentTimeMillis()
        }
    }

    private fun getLoggedInExtension(): String {
        val prefs =
            getSharedPreferences(
                "sipcore_prefs",
                MODE_PRIVATE
            )

        return cleanExtension(
            prefs.getString("extension", "")
                ?: prefs.getString("username", "")
                ?: prefs.getString("sipUsername", "")
                ?: ""
        )
    }

    private fun isSystemMessage(body: String): Boolean {
        val clean = body.trim()

        return clean.startsWith("SIPCORE_DELIVERED|", ignoreCase = true) ||
                clean.startsWith("SIPCORE_READ|", ignoreCase = true) ||
                clean.startsWith("SIPCORE_DELETE|", ignoreCase = true) ||
                clean.startsWith("SIPCORE_REACTION|", ignoreCase = true)
    }

    private fun cleanMessagePreview(body: String): String {
        var clean =
            body.trim()

        if (clean.isBlank()) {
            return "New message"
        }

        if (clean.startsWith("SIPCORE_MSG|", ignoreCase = true)) {
            val parts =
                clean.split("|", limit = 3)

            if (parts.size >= 3) {
                clean = parts[2]
            }
        }

        if (clean.startsWith("SIPCORE_REPLY|", ignoreCase = true)) {
            val parts =
                clean.split("|", limit = 4)

            if (parts.size >= 4) {
                clean = parts[3]
            }
        }

        if (clean.startsWith("SIPCORE_MEDIA|voice|", ignoreCase = true)) {
            return "Voice note"
        }

        if (clean.startsWith("SIPCORE_MEDIA|attachment|", ignoreCase = true)) {
            return "Attachment"
        }

        return if (clean.length > 120) {
            clean.take(120) + "..."
        } else {
            clean
        }
    }

    private fun cleanExtension(value: String): String {
        val raw =
            value.trim()

        if (raw.isBlank()) {
            return ""
        }

        val insideBracket =
            raw.substringAfter("(", "")
                .substringBefore(")", "")

        val selected =
            insideBracket.ifBlank {
                raw
            }

        return selected
            .replace("sip:", "", ignoreCase = true)
            .replace("\"", "")
            .replace("<", "")
            .replace(">", "")
            .substringBefore("@")
            .trim()
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun handleWorkDeskPush(message: RemoteMessage) {
        val title =
            message.data["title"]
                ?: "WorkDesk"

        val body =
            message.data["body"]
                ?: "Task updated"

        val taskId =
            message.data["taskId"]
                ?: ""

        val companyId =
            message.data["companyId"]
                ?: ""

        println("FCM SERVICE: WorkDesk push received: $title - $body")

        NotificationHelper.showWorkDeskTask(
            context = this,
            title = title,
            body = body,
            taskId = taskId,
            companyId = companyId
        )
    }
}
