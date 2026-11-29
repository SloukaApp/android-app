package com.slouka.app.ui.views.snackbars

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals

internal data class SuccessSnackbarVisuals(
    override val message: String
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration = SnackbarDuration.Short
}
