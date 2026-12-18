package com.slouka.app.account

import com.slouka.app.account.session.AccountSession
import com.slouka.app.network.api.responses.AccountProfileResponse
import com.slouka.app.network.api.responses.DeviceResponse
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDetailsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun profileIncludesConsentAndEmailStatus() {
        val response = this.json.decodeFromString<AccountProfileResponse>(
            """{
                "id":"user","email":"member@example.com","email_confirmed":false,
                "consent_version":"v2","consent_accepted_at":"2026-06-04T12:15:00+03:00",
                "reminders_enabled":false
            }"""
        )
        val details = AccountDetails.from(response)
        assertEquals("member@example.com", details.email)
        assertEquals(false, details.emailConfirmed)
        assertEquals("v2", details.consentVersion)
        assertEquals(Instant.parse("2026-06-04T09:15:00Z"), details.consentAcceptedAt)
    }

    @Test
    fun missingStatusIsNotShownAsUnverified() {
        val response = this.json.decodeFromString<AccountProfileResponse>("""{"id":"user"}""")
        val details = AccountDetails.from(response)
        assertNull(details.emailConfirmed)
        assertNull(details.consentAcceptedAt)
        assertNull(details.consentVersion)
    }

    @Test
    fun sessionKeepsCreationAndLastAuthorizationSeparate() {
        val response = this.json.decodeFromString<DeviceResponse>(
            """{
                "id":"device","active":true,"created_at":"2026-06-01T14:00:00Z",
                "last_authorized_at":"2026-06-04T14:00:00Z"
            }"""
        )
        val session = AccountSession.from(response, "device")
        assertTrue(session.isCurrent)
        assertEquals(Instant.parse("2026-06-01T14:00:00Z"), session.createdAt)
        assertEquals(Instant.parse("2026-06-04T14:00:00Z"), session.lastAuthorizedAt)
        val other = AccountSession.from(response.copy(createdAt = null), "other")
        assertFalse(other.isCurrent)
        assertNull(other.createdAt)
    }
}
