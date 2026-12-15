package com.slouka.app.ui.views.buttons

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.slouka.app.ui.theme.emphasized

@Composable
internal fun PrimaryButtonLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.labelLarge.emphasized, textAlign = TextAlign.Center)
}
