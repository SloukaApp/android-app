package com.slouka.app.ui.views.dialogs

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.slouka.app.R
import com.slouka.app.ui.views.decos.DialogHero

@Composable
internal fun DeleteConfirmationDialog(
    state: ItemDeletionViewState,
    @StringRes title: Int,
    @StringRes message: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    SloukaAlertDialog(
        hero = DialogHero.DELETE,
        title = title,
        onDismiss = onDismiss,
        confirmLabel = R.string.common_delete,
        onConfirm = onConfirm,
        busy = state.isDeleting,
        error = state.error
    ) {
        Text(stringResource(message, state.name))
    }
}
