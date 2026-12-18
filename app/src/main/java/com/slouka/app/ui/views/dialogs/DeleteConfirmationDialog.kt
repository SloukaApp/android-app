package com.slouka.app.ui.views.dialogs

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.slouka.app.R
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel

@Composable
internal fun DeleteConfirmationDialog(
    state: ItemDeletionViewState,
    @StringRes title: Int,
    @StringRes message: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val seconds = rememberRetrySeconds(state.error)
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = !state.isDeleting,
            dismissOnClickOutside = !state.isDeleting
        ),
        icon = {
            Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = colors.error
            )
        },
        title = {
            Text(stringResource(title), textAlign = TextAlign.Center)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(message, state.name))
                AnimatedVisibility(visible = state.error != null) { state.error?.let { ErrorNotice(it) } }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isDeleting) { Text(stringResource(R.string.common_cancel)) }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !state.isDeleting && seconds == 0,
                colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
            ) {
                if (state.isDeleting) {
                    CircularProgressIndicator(Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp, color = colors.error)
                } else {
                    val action = if (state.error == null) R.string.common_delete else R.string.network_retry
                    Text(retryLabel(action, seconds))
                }
            }
        }
    )
}
