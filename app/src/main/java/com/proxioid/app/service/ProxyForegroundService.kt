package com.proxioid.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.proxioid.app.MainActivity
import com.proxioid.app.ProxioidApp

class ProxyForegroundService : Service() {

    companion object {
        const val ACTION_START = "com.proxioid.app.service.START"
        const val ACTION_STOP = "com.proxioid.app.service.STOP"
        const val EXTRA_TYPE = "type"
        const val EXTRA_TITLE = "title"
        const val EXTRA_SUMMARY = "summary"
        const val TYPE_NGINX = "nginx"
        const val TYPE_FRP = "frp"
        const val CHANNEL_ID = "proxy_service"
        const val NOTIFICATION_ID_NGINX = 1001
        const val NOTIFICATION_ID_FRP = 1002

        fun start(context: Context, type: String, title: String, summary: String) {
            val intent = Intent(context, ProxyForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TYPE, type)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUMMARY, summary)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context, type: String) {
            val intent = Intent(context, ProxyForegroundService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_TYPE, type)
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val type = intent.getStringExtra(EXTRA_TYPE) ?: return START_NOT_STICKY
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Proxy 运行中"
                val summary = intent.getStringExtra(EXTRA_SUMMARY) ?: ""
                val notificationId = when (type) {
                    TYPE_NGINX -> NOTIFICATION_ID_NGINX
                    TYPE_FRP -> NOTIFICATION_ID_FRP
                    else -> return START_NOT_STICKY
                }
                startForeground(notificationId, buildNotification(title, summary))
            }
            ACTION_STOP -> {
                val type = intent.getStringExtra(EXTRA_TYPE)
                val notificationId = when (type) {
                    TYPE_NGINX -> NOTIFICATION_ID_NGINX
                    TYPE_FRP -> NOTIFICATION_ID_FRP
                    else -> 0
                }
                if (notificationId > 0) {
                    stopForeground(notificationId)
                }
                // Check if any services still running
                val app = application as ProxioidApp
                val nginxRunning = app.container.nginxService.nginxState.value.isRunning
                val frpRunning = app.container.frpService.frpState.value.isRunning
                if (!nginxRunning && !frpRunning) {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "代理服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Nginx / FRP 后台运行通知"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, summary: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(summary)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
}
