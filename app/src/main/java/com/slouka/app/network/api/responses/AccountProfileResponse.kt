package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AccountProfileResponse(
    val id: String,
    val email: String? = null,
    @SerialName("email_confirmed")
    val emailConfirmed: Boolean? = null,
    @SerialName("consent_version")
    val consentVersion: String? = null,
    @SerialName("consent_accepted_at")
    val consentAcceptedAt: String? = null,
    val timezone: String? = null,
    @SerialName("reminder_time")
    val reminderTime: String? = null,
    @SerialName("onboarding_completed")
    val onboardingCompleted: Boolean = false
)
