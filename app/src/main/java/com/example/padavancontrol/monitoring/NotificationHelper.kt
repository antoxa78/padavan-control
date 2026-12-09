package com.example.padavancontrol.monitoring

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.padavancontrol.MainActivity

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "padavan_router_alerts"
        const val CHANNEL_NAME = "Router Event Alerts"
        const val CHANNEL_DESC = "Notifications for WAN drops, temperature warnings, or new devices."

        // Separate IDs so a temperature warning is not replaced by a WAN or
        // new-device notification posted during the same worker run.
        const val NOTIFICATION_ID_TEMPERATURE = 1001
        const val NOTIFICATION_ID_WAN = 1002
        const val NOTIFICATION_ID_ROUTER = 1003
        const val NOTIFICATION_ID_DEVICE_BASE = 1100
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = CHANNEL_DESC
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun showNotification(
        title: String,
        message: String,
        notificationId: Int = NOTIFICATION_ID_ROUTER
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning) // Using system icon to be safe
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        manager.notify(notificationId, builder.build())
    }
}
