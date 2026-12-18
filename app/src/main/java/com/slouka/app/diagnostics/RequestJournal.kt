package com.slouka.app.diagnostics

import android.content.Context
import android.os.SystemClock
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response

@Singleton
internal class RequestJournal @Inject constructor(@ApplicationContext context: Context) : Interceptor {
    private val store by lazy { context.getSharedPreferences("network_diagnostics", Context.MODE_PRIVATE) }
    @Volatile var lastRequest: RequestRecord? = null
        private set
    @Volatile var lastRefresh: RequestRecord? = null
        private set

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val start = SystemClock.elapsedRealtime()
        fun record(response: Response?, failure: IOException?) {
            if (chain.call().isCanceled()) return
            val duration = SystemClock.elapsedRealtime() - start
            // Diagnostics must never change the outcome of an API call.
            runCatching {
                val item = RequestRecord.create(request, duration, response?.code, failure, response?.header("X-Request-ID"))
                this.lastRequest = item
                if (item.operation == "POST auth/refresh") this.lastRefresh = item
                if (item.failed) this.append(item)
            }
        }

        return try {
            chain.proceed(request).also { record(it, null) }
        } catch (failure: IOException) {
            record(null, failure)
            throw failure
        }
    }

    @Synchronized
    fun errors(): List<RequestRecord> = runCatching {
        Json.decodeFromString<List<RequestRecord>>(this.store.getString(Errors, null) ?: "[]").take(Limit)
    }.getOrDefault(emptyList())

    @Synchronized
    private fun append(item: RequestRecord) {
        val recent = listOf(item) + this.errors().take(Limit - 1)
        this.store.edit { putString(Errors, Json.encodeToString(recent)) }
    }

    private companion object {
        const val Errors = "errors"
        const val Limit = 50
    }
}
