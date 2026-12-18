package com.slouka.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.slouka.app.account.session.SessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
internal class ReminderSnoozeReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var sessions: SessionManager

    override fun onReceive(context: Context, intent: Intent) {
        val accountId = intent.getStringExtra(ReminderScheduler.AccountId) ?: return
        val pending = this.goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (sessions.hasStoredSession() && sessions.accountId.value == accountId) scheduler.snooze(accountId)
            } finally {
                pending.finish()
            }
        }
    }
}
