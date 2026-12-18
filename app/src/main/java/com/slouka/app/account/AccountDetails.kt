package com.slouka.app.account

import com.slouka.app.network.api.responses.AccountProfileResponse
import kotlin.time.Instant

internal data class AccountDetails(
    val id: String,
    val email: String?,
    val emailConfirmed: Boolean?,
    val consentVersion: String?,
    val consentAcceptedAt: Instant?
) {
    companion object {
        fun from(profile: AccountProfileResponse) = AccountDetails(
            id = profile.id,
            email = profile.email?.takeIf { it.isNotBlank() },
            emailConfirmed = profile.emailConfirmed,
            consentVersion = profile.consentVersion?.takeIf { it.isNotBlank() },
            consentAcceptedAt = profile.consentAcceptedAt?.let(Instant::parse)
        )
    }
}
