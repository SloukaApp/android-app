package com.slouka.app.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.slouka.app.account.session.SessionManager
import com.slouka.app.decks.local.DecksDatabase
import com.slouka.app.notifications.ReminderRepository
import com.slouka.app.notifications.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class DiagnosticsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val journal: RequestJournal,
    private val session: SessionManager,
    private val database: DecksDatabase,
    private val reminders: ReminderRepository,
    private val scheduler: ReminderScheduler
) {
    suspend fun snapshot(): DiagnosticsSnapshot = withContext(Dispatchers.IO) {
        val accountId = session.accountId.value
        val dao = database.decksDao()
        val storage = optional { database.openHelper.readableDatabase }
        val enabled = reminders.localSettings()?.enabled == true
        DiagnosticsSnapshot(
            network = transport(),
            lastRequest = journal.lastRequest,
            lastRefresh = journal.lastRefresh,
            accessExpiresAt = optional { session.getTokens()?.expiresAt },
            databaseVersion = storage?.version,
            databaseBytes = storage?.let { db ->
                listOf("", "-wal", "-shm").sumOf { suffix -> java.io.File(db.path + suffix).length() }
            },
            deckCount = accountId?.let { optional { dao.deckCount(it) } },
            cardCount = accountId?.let { optional { dao.cachedCardCount(it) } },
            notificationPermission = reminders.canNotify(),
            remindersEnabled = enabled,
            scheduledAt = if (enabled) optional { scheduler.nextReminderAt() } else null,
            errors = journal.errors()
        )
    }

    private inline fun <T> optional(read: () -> T): T? = try {
        read()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun transport(): NetworkTransport {
        val manager = this.context.getSystemService(ConnectivityManager::class.java)
        val network = manager.getNetworkCapabilities(manager.activeNetwork) ?: return NetworkTransport.OFFLINE
        return when {
            network.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransport.VPN
            network.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            network.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.MOBILE
            network.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            else -> NetworkTransport.OTHER
        }
    }
}
