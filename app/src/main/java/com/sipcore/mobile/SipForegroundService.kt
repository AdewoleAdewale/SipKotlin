package com.sipcore.mobile

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class SipForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        acquireWakeLock()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        val notification = buildForegroundNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startAsForegroundAndroidR(notification)
        } else {
            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification
            )
        }

        acquireWakeLock()

        return START_STICKY
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent =
            Intent(this, MainActivity::class.java).apply {
                flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

        val pendingIntent =
            PendingIntent.getActivity(
                this,
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

        return NotificationCompat.Builder(this, "calls")
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("SIPCore active")
            .setContentText("Ready to receive calls and messages")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun startAsForegroundAndroidR(notification: Notification) {
        try {
            var serviceType =
                ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                serviceType =
                    serviceType or
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }

            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification,
                serviceType
            )
        } catch (ex: Exception) {
            ex.printStackTrace()

            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification
            )
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return

            val powerManager =
                getSystemService(Context.POWER_SERVICE) as PowerManager

            wakeLock =
                powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "SIPCore:SipForegroundWakeLock"
                ).apply {
                    setReferenceCounted(false)
                    acquire(10 * 60 * 1000L)
                }

        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }

            wakeLock = null
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}