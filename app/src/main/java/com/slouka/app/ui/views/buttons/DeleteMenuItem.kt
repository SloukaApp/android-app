package com.slouka.app.ui.views.buttons

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

@Composable
internal fun DeleteMenuItem(@StringRes label: Int, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.error
    DropdownMenuItem(
        text = { Text(stringResource(label), color = color) },
        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = color) },
        onClick = onClick
    )
}
