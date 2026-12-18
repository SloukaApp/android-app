package com.slouka.app.diagnostics

import com.slouka.app.network.api.DecksApi
import java.io.IOException
import kotlinx.serialization.json.Json
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Invocation
import retrofit2.Retrofit
import retrofit2.http.GET

class RequestRecordTest {
    private val request = Request.Builder()
        .url("https://example.invalid/decks/private-id?q=private-search")
        .header("Authorization", "Bearer private-value")
        .build()

    @Test
    fun keepsOnlyTemplateAndSafeResponseMetadata() {
        val method = DecksApi::class.java.declaredMethods.first {
            it.getAnnotation(GET::class.java)?.value == "decks/{deck_id}/cards/"
        }
        val service = Retrofit.Builder().baseUrl("https://example.invalid/").build().create(DecksApi::class.java)
        val invocation = Invocation.of(DecksApi::class.java, service, method, listOf("private-id"))
        val tagged = this.request.newBuilder().tag(Invocation::class.java, invocation).build()
        val record = RequestRecord.create(tagged, 135, 503, null, "req-123")
        assertEquals("GET decks/{deck_id}/cards/", record.operation)
        assertEquals("req-123", record.requestId)
        assertTrue(record.failed)
        assertFalse(Json.encodeToString(record).contains("private"))
    }

    @Test
    fun omitsExceptionMessagesAndInvalidRequestIds() {
        val record = RequestRecord.create(this.request, 15, null, IOException("private message"), "invalid id")
        assertTrue(record.failed)
        assertNull(record.requestId)
        assertEquals("IOException", record.failure)
        assertFalse(Json.encodeToString(record).contains("private"))
        assertFalse(RequestRecord.create(this.request, 15, 204, null, null).failed)
    }
}
