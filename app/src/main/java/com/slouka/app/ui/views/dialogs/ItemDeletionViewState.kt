package com.slouka.app.ui.views.dialogs

import com.slouka.app.ui.errors.ErrorViewState

internal data class ItemDeletionViewState(
    val id: String,
    val name: String,
    val isDeleting: Boolean = false,
    val error: ErrorViewState? = null
)
