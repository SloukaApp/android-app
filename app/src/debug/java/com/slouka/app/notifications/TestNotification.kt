package com.slouka.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.slouka.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class TestNotification @Inject constructor(@ApplicationContext private val context: Context) {
    fun show(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            this.context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!NotificationManagerCompat.from(this.context).areNotificationsEnabled()) return false

        val manager = this.context.getSystemService(NotificationManager::class.java)
        val channel = "debug_preview"
        val title = this.context.getString(R.string.debug_tools)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channel, title, NotificationManager.IMPORTANCE_DEFAULT))
            if (manager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        val notification = NotificationCompat.Builder(this.context, channel)
            .setSmallIcon(R.drawable.ic_reminder_flame)
            .setContentTitle(title)
            .setContentText(this.context.getString(R.string.reminder_message))
            .setTimeoutAfter(30000)
            .build()
        manager.notify(102, notification)
        return true
    }
}
