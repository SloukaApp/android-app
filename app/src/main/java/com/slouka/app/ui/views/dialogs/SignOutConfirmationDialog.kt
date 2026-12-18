package com.slouka.app.ui.views.dialogs

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.slouka.app.R

@Composable
internal fun SignOutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    allDevices: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (allDevices) Icons.Rounded.Devices else Icons.AutoMirrored.Rounded.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = if (allDevices) colors.error else colors.primary
            )
        },
        title = {
            Text(
                stringResource(if (allDevices) R.string.sign_out_all_title else R.string.sign_out_title),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                stringResource(if (allDevices) R.string.sign_out_all_message else R.string.sign_out_message),
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
        confirmButton = {
            if (allDevices) {
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
                ) {
                    Text(stringResource(R.string.sessions_sign_out_all))
                }
            } else {
                TextButton(onClick = onConfirm) { Text(stringResource(R.string.account_menu_logout)) }
            }
        }
    )
}
