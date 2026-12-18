package com.slouka.app.account.session

import com.slouka.app.network.api.responses.DeviceResponse
import kotlin.time.Instant

data class AccountSession(
    val id: String,
    val lastAuthorizedAt: Instant,
    val isCurrent: Boolean,
    val createdAt: Instant? = null
) {
    companion object {
        internal fun from(device: DeviceResponse, currentDeviceId: String) = AccountSession(
            id = device.id,
            lastAuthorizedAt = Instant.parse(device.lastAuthorizedAt),
            isCurrent = device.id == currentDeviceId,
            createdAt = device.createdAt?.let(Instant::parse)
        )
    }
}
