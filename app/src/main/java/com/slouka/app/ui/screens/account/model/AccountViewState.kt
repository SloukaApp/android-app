package com.slouka.app.ui.screens.account.model

import com.slouka.app.account.AccountDetails
import com.slouka.app.ui.errors.ErrorViewState

internal data class AccountViewState(
    val expanded: Boolean = false,
    val details: AccountDetails? = null,
    val isLoading: Boolean = false,
    val error: ErrorViewState? = null
)
