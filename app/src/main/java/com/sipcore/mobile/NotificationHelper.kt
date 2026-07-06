package com.sipcore.mobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat


object NotificationHelper {

    const val INCOMING_CALL_NOTIFICATION_ID = 1001
    const val FOREGROUND_NOTIFICATION_ID = 9001

    private var ringtonePlayer: MediaPlayer? = null

    private var lastIncomingCaller = ""
    private var lastIncomingCallTime = 0L

    private val recentMessageNotifications =
        mutableMapOf<String, Long>()

    private const val CALL_NOTIFICATION_COOLDOWN_MS = 7000L
    private const val MESSAGE_NOTIFICATION_COOLDOWN_MS = 5000L
    private const val MESSAGE_NOTIFICATION_CACHE_TTL_MS = 60_000L

    private fun cleanExtension(value: String): String {
        val raw = value.trim()

        if (raw.isBlank()) return ""

        val insideBracket = raw
            .substringAfter("(", "")
            .substringBefore(")", "")

        val selected = insideBracket.ifBlank { raw }

        return selected
            .replace("sip:", "", ignoreCase = true)
            .replace("\"", "")
            .replace("<", "")
            .replace(">", "")
            .substringBefore("@")
            .trim()
    }

    private fun messageNotificationId(from: String): Int {
        return "message-${cleanExtension(from)}".hashCode()
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val callChannel = NotificationChannel(
                "calls",
                "Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming and active SIP calls"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val messageChannel = NotificationChannel(
                "messages",
                "Messages",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "SIP MESSAGE notifications"
            }

            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            manager.createNotificationChannel(callChannel)
            manager.createNotificationChannel(messageChannel)
        }
    }

    fun cancelIncomingCall(context: Context) {
        NotificationManagerCompat
            .from(context)
            .cancel(INCOMING_CALL_NOTIFICATION_ID)

        lastIncomingCaller = ""
        lastIncomingCallTime = 0L

        stopRingtone()
    }

    fun cancelMessage(context: Context, extension: String) {
        NotificationManagerCompat
            .from(context)
            .cancel(messageNotificationId(extension))
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showMessage(
        context: Context,
        from: String,
        body: String
    ) {
        val cleanFrom = cleanExtension(from)
        val notificationId = messageNotificationId(cleanFrom)

        val key = "$cleanFrom|${body.trim()}"
        val now = System.currentTimeMillis()

        recentMessageNotifications.entries.removeIf {
            now - it.value > MESSAGE_NOTIFICATION_CACHE_TTL_MS
        }

        val lastShown = recentMessageNotifications[key] ?: 0L

        if (now - lastShown < MESSAGE_NOTIFICATION_COOLDOWN_MS) {
            return
        }

        recentMessageNotifications[key] = now

        val intent = Intent(context, MainActivity::class.java).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP

            putExtra("fromPush", true)
            putExtra("openChat", true)
            putExtra("conversationExtension", cleanFrom)
        }

        val pendingIntent =
            PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

        val notification =
            NotificationCompat.Builder(context, "messages")
                .setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentTitle("Message from $from")
                .setContentText(body)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(body)
                )
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setGroup("sipcore_messages")
                .build()

        NotificationManagerCompat
            .from(context)
            .notify(notificationId, notification)

        playMessageSound(context)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showIncomingCall(
        context: Context,
        caller: String
    ) {
        val cleanCaller = cleanExtension(caller)
        val now = System.currentTimeMillis()

        if (
            cleanCaller == lastIncomingCaller &&
            now - lastIncomingCallTime < CALL_NOTIFICATION_COOLDOWN_MS
        ) {
            return
        }

        lastIncomingCaller = cleanCaller
        lastIncomingCallTime = now

        val intent =
            Intent(context, IncomingCallActivity::class.java).apply {
                flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP

                putExtra("fromPush", true)
                putExtra("incomingCall", true)
                putExtra("caller", caller)
            }

        val pendingIntent =
            PendingIntent.getActivity(
                context,
                INCOMING_CALL_NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

        val notification =
            NotificationCompat.Builder(context, "calls")
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle("Incoming call")
                .setContentText(caller)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(pendingIntent, true)
                .setContentIntent(pendingIntent)
                .setAutoCancel(false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()

        NotificationManagerCompat
            .from(context)
            .notify(INCOMING_CALL_NOTIFICATION_ID, notification)

        startRingtone(context)
    }

    private fun playMessageSound(context: Context) {
        try {
            val player = MediaPlayer.create(context, R.raw.message)

            player?.setOnCompletionListener { completedPlayer ->
                completedPlayer.release()
            }

            player?.setOnErrorListener { errorPlayer, _, _ ->
                errorPlayer.release()
                true
            }

            player?.start()
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    fun startRingtone(context: Context) {
        if (ringtonePlayer?.isPlaying == true) return

        stopRingtone()

        try {
            ringtonePlayer = MediaPlayer.create(context, R.raw.ringtone)
            ringtonePlayer?.isLooping = true
            ringtonePlayer?.start()
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    fun stopRingtone() {
        try {
            ringtonePlayer?.stop()
            ringtonePlayer?.release()
            ringtonePlayer = null
        } catch (_: Exception) {
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showMeeting(
        context: Context,
        title: String,
        body: String,
        meetingId: String,
        companyId: String,
        conferenceNumber: String
    ) {
        val notificationId =
            if (meetingId.isNotBlank())
                "meeting-$meetingId".hashCode()
            else
                System.currentTimeMillis().toInt()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            putExtra("fromPush", true)
            putExtra("openMeeting", true)
            putExtra("meetingId", meetingId)
            putExtra("companyId", companyId)
            putExtra("conferenceNumber", conferenceNumber)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notification =
            NotificationCompat.Builder(context, "messages")
                .setSmallIcon(android.R.drawable.sym_call_outgoing)
                .setContentTitle(title.ifBlank { "SIPCore Meeting" })
                .setContentText(body.ifBlank { "Meeting invitation" })
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(body.ifBlank { "Meeting invitation" })
                )
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOnlyAlertOnce(true)
                .setGroup("sipcore_meetings")
                .build()

        NotificationManagerCompat
            .from(context)
            .notify(notificationId, notification)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showWorkDeskTask(
        context: Context,
        title: String,
        body: String,
        taskId: String,
        companyId: String
    ) {
        val notificationId =
            if (taskId.isNotBlank())
                "workdesk-$taskId".hashCode()
            else
                System.currentTimeMillis().toInt()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            putExtra("openWorkDeskTask", true)
            putExtra("taskId", taskId)
            putExtra("companyId", companyId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notification =
            NotificationCompat.Builder(context, "messages")
                .setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentTitle(title.ifBlank { "WorkDesk" })
                .setContentText(body.ifBlank { "Task updated" })
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(body.ifBlank { "Task updated" })
                )
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOnlyAlertOnce(true)
                .setGroup("sipcore_workdesk")
                .build()

        NotificationManagerCompat
            .from(context)
            .notify(notificationId, notification)
    }
}