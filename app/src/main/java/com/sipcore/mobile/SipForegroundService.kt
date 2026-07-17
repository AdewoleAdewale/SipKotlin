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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class SipForegroundService : Service() {

    companion object {
        const val ACTION_START =
            "com.sipcore.mobile.action.START_SIP_FOREGROUND"

        const val ACTION_STOP =
            "com.sipcore.mobile.action.STOP_SIP_FOREGROUND"

        private const val WAKE_LOCK_TIMEOUT_MS =
            10 * 60 * 1000L
    }

    private var wakeLock: PowerManager.WakeLock? = null

    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()

        try {
            NotificationHelper.createChannels(this)

            /*
             * Enter foreground mode immediately.
             *
             * Android may terminate a foreground service when
             * startForeground() is not called quickly enough.
             */
            ensureForegroundStarted()

            acquireWakeLock()

            /*
             * IMPORTANT:
             *
             * Do not create SipCoreManager here.
             * Do not call SipCoreHolder.manager?.start() here.
             * Do not construct a PJSIP Endpoint here.
             *
             * MainActivity/SipCoreManager owns SIP initialization.
             */
            if (SipCoreHolder.manager == null) {
                println(
                    "SipForegroundService: SIP manager is not available yet"
                )
            } else {
                println(
                    "SipForegroundService: using existing SIP manager"
                )
            }

        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return try {

            when (intent?.action) {
                ACTION_STOP -> {
                    stopForegroundService()
                    START_NOT_STICKY
                }

                else -> {
                    ensureForegroundStarted()
                    acquireWakeLock()

                    /*
                     * This service only keeps the application process
                     * available for SIP calls and notifications.
                     *
                     * It must not start or recreate PJSIP.
                     */
                    val manager = SipCoreHolder.manager

                    if (manager == null) {
                        println(
                            "SipForegroundService: awaiting SIP manager initialization"
                        )
                    } else {
                        println(
                            "SipForegroundService: SIP manager already attached"
                        )
                    }

                    START_STICKY
                }
            }

        } catch (ex: Exception) {
            ex.printStackTrace()

            /*
             * Keep the service available unless it was explicitly
             * requested to stop.
             */
            START_STICKY
        }
    }

    private fun ensureForegroundStarted() {
        if (foregroundStarted) {
            return
        }

        val notification =
            buildForegroundNotification()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForegroundWithServiceType(notification)
            } else {
                startForeground(
                    NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                    notification
                )
            }

            foregroundStarted = true

            println(
                "SipForegroundService: foreground mode started"
            )

        } catch (securityException: SecurityException) {
            securityException.printStackTrace()

            /*
             * Some Android versions or device manufacturers may
             * reject a requested foreground service type when its
             * permission is unavailable.
             *
             * Fall back to normal foreground mode.
             */
            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification
            )

            foregroundStarted = true

        } catch (ex: Exception) {
            ex.printStackTrace()

            /*
             * Final fallback.
             */
            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification
            )

            foregroundStarted = true
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent =
            Intent(
                this,
                MainActivity::class.java
            ).apply {
                flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

        val openAppPendingIntent =
            PendingIntent.getActivity(
                this,
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

        return NotificationCompat.Builder(
            this,
            "calls"
        )
            .setSmallIcon(
                android.R.drawable.sym_call_incoming
            )
            .setContentTitle("SIPCore active")
            .setContentText(
                "Ready to receive calls and messages"
            )
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(
                NotificationCompat.PRIORITY_LOW
            )
            .setCategory(
                NotificationCompat.CATEGORY_SERVICE
            )
            .setVisibility(
                NotificationCompat.VISIBILITY_PUBLIC
            )
            .build()
    }

    private fun startForegroundWithServiceType(
        notification: Notification
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification
            )

            return
        }

        var serviceType =
            ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL

        val microphonePermissionGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

        if (microphonePermissionGranted) {
            serviceType =
                serviceType or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        }

        try {
            startForeground(
                NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification,
                serviceType
            )

        } catch (securityException: SecurityException) {
            securityException.printStackTrace()

            /*
             * Retry without the microphone service type.
             */
            try {
                startForeground(
                    NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                startForeground(
                    NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                    notification
                )
            }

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
            val existingWakeLock =
                wakeLock

            if (existingWakeLock?.isHeld == true) {
                return
            }

            val powerManager =
                getSystemService(
                    Context.POWER_SERVICE
                ) as PowerManager

            wakeLock =
                powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "$packageName:SipForegroundWakeLock"
                ).apply {
                    setReferenceCounted(false)

                    acquire(
                        WAKE_LOCK_TIMEOUT_MS
                    )
                }

            println(
                "SipForegroundService: wake lock acquired"
            )

        } catch (securityException: SecurityException) {
            securityException.printStackTrace()

            wakeLock = null

        } catch (ex: Exception) {
            ex.printStackTrace()

            wakeLock = null
        }
    }

    private fun releaseWakeLock() {
        try {
            val existingWakeLock =
                wakeLock

            if (existingWakeLock?.isHeld == true) {
                existingWakeLock.release()
            }

            wakeLock = null

            println(
                "SipForegroundService: wake lock released"
            )

        } catch (ex: Exception) {
            ex.printStackTrace()

            wakeLock = null
        }
    }

    private fun stopForegroundService() {
        try {
            releaseWakeLock()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(
                    STOP_FOREGROUND_REMOVE
                )
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }

            foregroundStarted = false

            stopSelf()

            println(
                "SipForegroundService: service stopped"
            )

        } catch (ex: Exception) {
            ex.printStackTrace()

            stopSelf()
        }
    }

    override fun onTaskRemoved(
        rootIntent: Intent?
    ) {
        /*
         * START_STICKY allows Android to recreate the service when
         * the application task is removed.
         *
         * Do not restart PJSIP from this callback.
         */
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        releaseWakeLock()

        foregroundStarted = false

        /*
         * Do not call SipCoreHolder.manager?.stop() here.
         *
         * Android can recreate this service, and destroying PJSIP
         * here can cause overlapping stop/start operations.
         */
        super.onDestroy()
    }

    override fun onBind(
        intent: Intent?
    ): IBinder? = null
}