package com.slouka.app.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.slouka.app.network.api.responses.AccountProfileResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
internal class ReminderScheduler @Inject constructor(
    @ApplicationContext context: Context,
    private val store: ReminderStore,
    private val notifications: ReminderNotifications
) {
    private val work by lazy { WorkManager.getInstance(context) }

    @Synchronized
    fun setEnabled(accountId: String, enabled: Boolean) {
        this.store.setEnabled(accountId, enabled)
        if (enabled) this.schedule(accountId) else this.cancel()
    }

    @Synchronized
    fun update(profile: AccountProfileResponse) {
        val previous = this.store.settings(profile.id)
        val minutes = ReminderSettings.parseTime(profile.reminderTime)
        val timezone = profile.timezone ?: "UTC"
        this.store.setTime(profile.id, minutes, timezone)
        if (previous.enabled && (previous.minutes != minutes || previous.timezone != timezone)) {
            this.cancel()
            this.schedule(profile.id)
        }
    }

    @Synchronized
    fun schedule(accountId: String, following: Boolean = false) {
        val settings = this.store.settings(accountId)
        if (!settings.enabled) return
        val now = System.currentTimeMillis()
        val target = settings.nextAt(now)
        val policy = if (following) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP
        this.work.enqueueUniqueWork(Daily, policy, this.request(accountId, target, false))
    }

    fun snooze(accountId: String) {
        val settings = this.store.settings(accountId)
        val now = System.currentTimeMillis()
        val target = now + SnoozeMillis
        this.notifications.dismiss()
        if (!settings.enabled || settings.dateAt(now) != settings.dateAt(target)) return
        this.work.enqueueUniqueWork(Snooze, ExistingWorkPolicy.REPLACE, this.request(accountId, target, true))
    }

    private fun request(accountId: String, target: Long, snooze: Boolean) =
        OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(workDataOf(AccountId to accountId, Target to target, IsSnooze to snooze))
            .setInitialDelay((target - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .build()

    suspend fun nextReminderAt(): Long? = this.work.getWorkInfosForUniqueWorkFlow(Daily).first()
        .filterNot { it.state.isFinished }
        .map { it.nextScheduleTimeMillis }
        .filter { it in 1 until Long.MAX_VALUE }
        .minOrNull()

    fun dismiss() {
        this.notifications.dismiss()
        this.work.cancelUniqueWork(Snooze)
    }

    @Synchronized
    fun cancel() {
        this.work.cancelUniqueWork(Daily)
        this.dismiss()
    }

    companion object {
        val SnoozeMillis = TimeUnit.MINUTES.toMillis(30)
        const val AccountId = "account_id"
        const val Target = "target"
        const val IsSnooze = "is_snooze"
        private const val Daily = "daily_practice"
        private const val Snooze = "snooze_practice"
    }
}
