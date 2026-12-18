package com.slouka.app.diagnostics

import java.io.IOException
import kotlinx.serialization.Serializable
import okhttp3.Request
import retrofit2.Invocation
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

@Serializable
internal data class RequestRecord(
    val timestamp: Long,
    val operation: String,
    val duration: Long,
    val code: Int?,
    val failure: String?,
    val requestId: String?
) {
    val failed: Boolean get() = this.code == null || this.code >= 400

    companion object {
        private val requestIdPattern = Regex("[a-zA-Z0-9_-]{1,128}")

        fun create(request: Request, duration: Long, code: Int?, failure: IOException?, requestId: String?): RequestRecord {
            // Only use the Retrofit template. A resolved URL can contain searches and account IDs.
            val method = request.tag(Invocation::class.java)?.method()
            val path = method?.getAnnotation(GET::class.java)?.value
                ?: method?.getAnnotation(POST::class.java)?.value
                ?: method?.getAnnotation(PATCH::class.java)?.value
                ?: method?.getAnnotation(DELETE::class.java)?.value
            return RequestRecord(
                System.currentTimeMillis(),
                path?.let { "${request.method} ${it.substringBefore('?')}" } ?: request.method,
                duration, code, failure?.javaClass?.simpleName, requestId?.takeIf(requestIdPattern::matches)
            )
        }
    }
}
