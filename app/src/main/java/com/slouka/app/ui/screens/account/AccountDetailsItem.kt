package com.slouka.app.ui.screens.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.slouka.app.R
import com.slouka.app.account.AccountDetails
import com.slouka.app.ui.screens.account.model.AccountViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.settings.DetailValue
import com.slouka.app.ui.views.settings.ExpandableDetails
import com.slouka.app.ui.views.settings.GroupedList
import com.slouka.app.ui.views.settings.localDateTime
import kotlin.time.Instant

@Composable
internal fun AccountDetailsItem(
    email: String?,
    state: AccountViewState,
    enabled: Boolean,
    onToggle: () -> Unit,
    onRetry: () -> Unit
) {
    ExpandableDetails(
        title = stringResource(R.string.account_details),
        subtitle = email,
        icon = Icons.Rounded.Person,
        expanded = state.expanded,
        enabled = enabled,
        onToggle = onToggle
    ) {
        val details = state.details
        when {
            state.isLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error != null -> ErrorPlaceholder(state.error, enabled, onRetry = onRetry, compact = true)
            details != null -> {
                details.emailConfirmed?.let { confirmed ->
                    val status = if (confirmed) R.string.account_email_confirmed else R.string.account_email_unconfirmed
                    DetailValue(R.string.account_email_status, stringResource(status))
                }
                details.consentAcceptedAt?.let { DetailValue(R.string.account_consent_accepted, localDateTime(it)) }
                details.consentVersion?.let { DetailValue(R.string.account_consent_version, it) }
                DetailValue(R.string.account_id, details.id, selectable = true)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AccountDetailsPreview() {
    SloukaTheme {
        val details = AccountDetails(
            id = "00000000-0000-0000-0000-000000000001",
            email = stringResource(R.string.preview_account_email),
            emailConfirmed = true,
            consentVersion = "1.0",
            consentAcceptedAt = Instant.parse("2026-12-04T10:15:00Z")
        )
        GroupedList(count = 1) {
            AccountDetailsItem(details.email, AccountViewState(expanded = true, details = details), true, {}, {})
        }
    }
}
