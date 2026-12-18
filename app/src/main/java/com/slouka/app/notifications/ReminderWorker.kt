package com.slouka.app.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
internal class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: ReminderRepository
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val accountId = inputData.getString(ReminderScheduler.AccountId) ?: return@withContext Result.failure()
        val target = inputData.getLong(ReminderScheduler.Target, 0L)
        val snooze = inputData.getBoolean(ReminderScheduler.IsSnooze, false)
        repository.deliver(accountId, target, snooze)
        Result.success()
    }
}
