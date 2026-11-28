package com.slouka.app.ui.views.fields

import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.onFillData
import androidx.compose.ui.semantics.semantics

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
