package com.slouka.app.ui.views.fields

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.onFillData
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val PasswordPromptStartMillis = 450L

@Composable
internal fun rememberPasswordSave(): suspend () -> Unit {
    val autofill = LocalAutofillManager.current
    val window = LocalWindowInfo.current
    var committed by rememberSaveable { mutableStateOf(false) }

    return {
        if (autofill != null && !committed) {
            committed = true
            autofill.commit()
            // Android may skip the save prompt. Only bound the wait for it to open.
            withTimeoutOrNull(PasswordPromptStartMillis) {
                snapshotFlow { window.isWindowFocused }.first { !it }
            }
        }
        snapshotFlow { window.isWindowFocused }.first { it }
    }
}

internal fun Modifier.newPasswordAutofill(
    enabled: Boolean,
    onFill: (String) -> Unit
): Modifier = semantics {
    contentType = ContentType.NewPassword
    onFillData { data ->
        val password = data.textValue?.toString()
        if (!enabled || password.isNullOrEmpty()) return@onFillData false

        onFill(password)
        true
    }
}
