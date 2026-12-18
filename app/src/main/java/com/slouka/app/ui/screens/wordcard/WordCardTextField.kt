package com.slouka.app.ui.screens.wordcard

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewState
import com.slouka.app.ui.screens.wordcard.model.WordCardField

@Composable
internal fun WordCardTextField(
    state: WordCardEditorViewState,
    field: WordCardField,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: @Composable () -> Unit,
    enabled: Boolean,
    readOnly: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val error = state.fieldErrors[field]
    val first = state.fieldErrors.keys.firstOrNull() == field
    val attempt = remember(state.invalidAttempt) { if (error == null) 0 else state.invalidAttempt }
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(state.invalidAttempt) {
        if (first) {
            withFrameNanos { }
            requester.bringIntoView()
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .bringIntoViewRequester(requester)
            .rememberInvalidInputFeedback(attempt, vibrate = first),
        label = label,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = minLines,
        trailingIcon = trailingIcon,
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } }
    )
}
