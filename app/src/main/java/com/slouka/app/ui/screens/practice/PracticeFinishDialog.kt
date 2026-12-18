package com.slouka.app.ui.screens.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.slouka.app.R
import com.slouka.app.ui.screens.practice.model.PracticeFinishViewState
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel

@Composable
internal fun PracticeFinishDialog(state: PracticeFinishViewState, onEvent: (PracticeViewEvent) -> Unit) {
    val seconds = rememberRetrySeconds(state.error)
    val dismiss = { onEvent(PracticeViewEvent.DismissFinish) }
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = !state.isFinishing,
            dismissOnClickOutside = !state.isFinishing
        ),
        icon = {
            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(32.dp), tint = colors.primary)
        },
        title = { Text(stringResource(R.string.practice_finish_title), textAlign = TextAlign.Center) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.practice_finish_message))
                state.error?.let { ErrorNotice(it) }
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss, enabled = !state.isFinishing) { Text(stringResource(R.string.common_cancel)) }
        },
        confirmButton = {
            Button(onClick = { onEvent(PracticeViewEvent.ConfirmFinish) }, enabled = !state.isFinishing && seconds == 0) {
                if (state.isFinishing) {
                    CircularProgressIndicator(Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
                } else {
                    val action = if (state.error == null) R.string.practice_finish else R.string.network_retry
                    Text(retryLabel(action, seconds))
                }
            }
        }
    )
}

@Preview
@Composable
private fun PracticeFinishDialogPreview() {
    SloukaTheme {
        PracticeFinishDialog(PracticeFinishViewState(), onEvent = {})
    }
}
