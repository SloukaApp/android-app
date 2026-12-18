package com.slouka.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.slouka.app.R
import com.slouka.app.settings.AppLanguagePreferences
import com.slouka.app.ui.LoginActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ReminderNotifications @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val prefs = context.getSharedPreferences("practice_reminders", Context.MODE_PRIVATE)

    fun canPost(): Boolean {
        if (!NotificationManagerCompat.from(this.context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            this.manager.getNotificationChannel(Channel)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun show(accountId: String, reminder: PracticeReminder, expiresAt: Long, snoozed: Boolean): Boolean {
        if (!this.canPost()) return false
        val (days, due) = reminder
        val remaining = expiresAt - System.currentTimeMillis()
        if (remaining <= 0) return false
        val localized = AppLanguagePreferences.localize(this.context, AppLanguagePreferences.get(this.context))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            this.manager.createNotificationChannel(
                NotificationChannel(Channel, localized.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val title = if (days > 0) localized.resources.getQuantityString(R.plurals.reminder_streak_title, days, days)
        else localized.getString(R.string.reminder_title)
        val text = when {
            days > 0 -> localized.getString(R.string.reminder_streak_message)
            due > 0 -> localized.resources.getQuantityString(R.plurals.reminder_due, due, due)
            else -> localized.getString(R.string.reminder_message)
        }
        val token = UUID.randomUUID().toString()
        val open = Intent(this.context, LoginActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(OpenPractice, token)
        val pending = PendingIntent.getActivity(this.context, 0, open, Flags)
        val builder = NotificationCompat.Builder(this.context, Channel)
            .setSmallIcon(if (days > 0) R.drawable.ic_reminder_flame else R.drawable.ic_nav_cards_rounded_filled)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setTimeoutAfter(remaining)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .addAction(0, localized.getString(R.string.practice_start), pending)
        if (!snoozed && remaining > ReminderScheduler.SnoozeMillis) {
            val later = Intent(this.context, ReminderSnoozeReceiver::class.java)
                .putExtra(ReminderScheduler.AccountId, accountId)
            builder.addAction(
                0, localized.getString(R.string.reminder_later),
                PendingIntent.getBroadcast(this.context, 0, later, Flags)
            )
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            this.context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        this.prefs.edit { putString(OpenPractice, token) }
        this.manager.notify(NotificationId, builder.build())
        return true
    }

    fun consume(intent: Intent): Boolean {
        val token = intent.getStringExtra(OpenPractice) ?: return false
        if (this.prefs.getString(OpenPractice, null) != token) return false
        this.dismiss()
        return true
    }

    fun dismiss() {
        this.prefs.edit { remove(OpenPractice) }
        this.manager.cancel(NotificationId)
    }

    companion object {
        private const val Channel = "practice_reminders"
        private const val OpenPractice = "open_practice"
        private const val NotificationId = 101
        private const val Flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
