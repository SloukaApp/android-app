package com.slouka.app.network

import android.os.SystemClock
import android.util.Log
import com.slouka.app.network.api.DecksApi
import com.slouka.app.network.api.PracticeApi
import java.io.IOException
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.Response
import retrofit2.Invocation

internal class ApiRequestDiagnostics private constructor(private val operation: String) : EventListener() {
    companion object {
        private const val LOG_TAG = "SloukaApi"
        private const val REQUEST_ID_HEADER = "X-Request-ID"
        private val mRequestIdPattern = Regex("[a-zA-Z0-9._-]{1,128}")

        fun forCall(call: Call): ApiRequestDiagnostics? {
            val request = call.request()
            val method = request.tag(Invocation::class.java)?.method() ?: return null
            val service = method.declaringClass
            if (service != DecksApi::class.java && service != PracticeApi::class.java) return null
            return ApiRequestDiagnostics("${request.method} ${service.simpleName}.${method.name}")
        }
    }

    private var mStartedAt = 0L

    override fun callStart(call: Call) {
        this.mStartedAt = SystemClock.elapsedRealtime()
    }

    override fun responseHeadersEnd(call: Call, response: Response) {
        val requestId = response.header(REQUEST_ID_HEADER)?.takeIf(mRequestIdPattern::matches) ?: "-"
        Log.i(LOG_TAG, "${this.operation} HTTP ${response.code} $REQUEST_ID_HEADER=$requestId after ${this.elapsedMillis()} ms")
    }

    override fun callFailed(call: Call, ioe: IOException) {
        Log.w(LOG_TAG, "${this.operation} failed after ${this.elapsedMillis()} ms: ${ioe.javaClass.simpleName}")
    }

    private fun elapsedMillis() = SystemClock.elapsedRealtime() - this.mStartedAt
}
