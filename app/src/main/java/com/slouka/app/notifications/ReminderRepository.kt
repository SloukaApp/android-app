package com.slouka.app.notifications

import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionManager
import com.slouka.app.decks.DecksRepository
import com.slouka.app.decks.local.DecksDatabase
import com.slouka.app.network.api.AccountApi
import com.slouka.app.network.api.requests.UpdateReminderTimeRequest
import com.slouka.app.stats.StatsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Instant
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@Singleton
internal class ReminderRepository @Inject constructor(
    private val api: AccountApi,
    private val requests: AccountDataRequests,
    private val sessions: SessionManager,
    private val stats: StatsRepository,
    private val decks: DecksRepository,
    private val database: DecksDatabase,
    private val store: ReminderStore,
    private val scheduler: ReminderScheduler,
    private val notifications: ReminderNotifications
) {
    fun localSettings(): ReminderSettings? = this.requests.accountId.value?.let(this.store::settings)

    fun setEnabled(enabled: Boolean): ReminderSettings? {
        val id = this.requests.accountId.value ?: return null
        this.scheduler.setEnabled(id, enabled)
        return this.store.settings(id)
    }

    fun canNotify(): Boolean = this.notifications.canPost()

    suspend fun sync(minutes: Int? = null): Result<ReminderSettings> = this.requests.request { session, id ->
        val profile = if (minutes == null) this.api.getProfile(session)
        else this.api.updateReminderTime(UpdateReminderTimeRequest(ReminderSettings.apiTime(minutes)), session)
        check(profile.id == id)
        this.requests.save(session) {
            this.scheduler.update(profile)
            this.store.settings(id)
        }
    }

    suspend fun resume() {
        val id = this.requests.accountId.filterNotNull().first()
        if (!this.store.settings(id).enabled) return
        this.scheduler.schedule(id)
        this.sync()
    }

    fun reviewed() {
        if (this.localSettings()?.enabled == true) this.scheduler.dismiss()
    }

    suspend fun deliver(accountId: String, target: Long, snooze: Boolean) {
        val session = this.sessions.getTokens() ?: return
        if (this.requests.accountId.value != accountId) return
        val settings = this.store.settings(accountId)
        if (!settings.enabled) return
        try {
            val now = System.currentTimeMillis()
            val day = settings.dateAt(now)
            if (!settings.canDeliver(target, now, this.store.lastDay(accountId), snooze) || !this.notifications.canPost()) return
            val synced = this.sync().getOrDefault(settings)
            if (synced != settings) return

            val streak = this.stats.getStreak(refresh = true).getOrNull()?.takeIf { it.today == day }
            if (streak?.activeToday == true) return
            val page = this.decks.listDecks().getOrNull()
            val counts = page?.takeIf { it.total == it.decks.size.toLong() }?.decks?.map { it.cardCounts }
            val latest = this.database.practiceDao().lastReview(accountId)
            val reviewed = latest?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() }
                ?.let(settings::dateAt) == day
            val reminder = PracticeReminder.create(streak?.days ?: 0, reviewed, counts) ?: return
            if (!this.sessions.isCurrentSession(session) || this.store.settings(accountId) != settings ||
                settings.dateAt(System.currentTimeMillis()) != day
            ) return
            val expiresAt = settings.copy(minutes = 0).nextAt(now)
            if (this.notifications.show(accountId, reminder, expiresAt, snooze)) {
                this.store.markShown(accountId, day)
            }
        } finally {
            if (!snooze && this.sessions.isCurrentSession(session) && this.store.settings(accountId) == settings) {
                this.scheduler.schedule(accountId, following = true)
            }
        }
    }
}
