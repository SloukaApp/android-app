package com.slouka.app.ui.views.settings

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.ExpansionMotion
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.decos.AnimatedToggleIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimeDialog(minutes: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val state = rememberTimePickerState(minutes / 60, minutes % 60, DateFormat.is24HourFormat(LocalContext.current))
    val compact = currentAppWindowInfo().compactHeight
    val layout = if (compact) TimePickerLayoutType.Horizontal else TimePickerLayoutType.Vertical
    var dial by rememberSaveable { mutableStateOf(true) }
    TimePickerDialog(
        onDismissRequest = onDismiss,
        modifier = if (compact && !dial) Modifier.imePadding().verticalScroll(rememberScrollState()) else Modifier,
        title = {
            Text(
                stringResource(R.string.reminder_time),
                modifier = Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.labelLarge
            )
        },
        modeToggleButton = {
            val focus = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            IconButton(onClick = {
                if (!dial) {
                    focus.clearFocus()
                    keyboard?.hide()
                }
                dial = !dial
            }) {
                AnimatedToggleIcon(
                    if (dial) Icons.Rounded.Keyboard else Icons.Rounded.Schedule,
                    stringResource(if (dial) R.string.reminder_keyboard else R.string.reminder_clock)
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
        confirmButton = {
            TextButton(onClick = { onSave(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.reminder_save)) }
        }
    ) {
        AnimatedContent(
            targetState = dial,
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                val duration = if (targetState) ExpansionMotion.ExpandMillis else ExpansionMotion.CollapseMillis
                val crossfade = tween<Float>(duration)
                (fadeIn(crossfade) togetherWith fadeOut(crossfade)).using(SizeTransform { _, _ -> tween(duration) })
            },
            label = "reminder_time_mode"
        ) { showDial ->
            if (showDial) TimePicker(state, layoutType = layout) else TimeInput(state)
        }
    }
}

@Preview
@Composable
private fun ReminderTimeDialogPreview() {
    SloukaTheme { ReminderTimeDialog(19 * 60, {}, {}) }
}
