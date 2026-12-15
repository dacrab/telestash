package com.telestash.backup

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.telestash.R

/** Notification for the background backup pass, shown while the worker runs. */
object BackupNotifications {
    private const val CHANNEL_ID = "telestash-backup"
    const val NOTIFICATION_ID = 1

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Backup", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            },
        )
    }

    fun progress(
        context: Context,
        done: Int,
        total: Int,
    ): Notification =
        NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Backing up")
            .setContentText("$done of $total items")
            .setProgress(total, done, total <= 0)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
}
