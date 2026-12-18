package com.slouka.app.notifications

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ReminderStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("practice_reminders", Context.MODE_PRIVATE)

    fun settings(accountId: String) = ReminderSettings(
        enabled = this.prefs.getBoolean("enabled_$accountId", false),
        minutes = this.prefs.getInt("minutes_$accountId", ReminderSettings.DefaultMinutes),
        timezone = this.prefs.getString("timezone_$accountId", null) ?: "UTC"
    )

    fun setEnabled(accountId: String, enabled: Boolean) {
        this.prefs.edit { putBoolean("enabled_$accountId", enabled) }
    }

    fun setTime(accountId: String, minutes: Int, timezone: String) {
        this.prefs.edit {
            putInt("minutes_$accountId", minutes)
            putString("timezone_$accountId", timezone)
        }
    }

    fun lastDay(accountId: String): String? = this.prefs.getString("last_day_$accountId", null)

    fun markShown(accountId: String, day: String) {
        this.prefs.edit { putString("last_day_$accountId", day) }
    }
}
