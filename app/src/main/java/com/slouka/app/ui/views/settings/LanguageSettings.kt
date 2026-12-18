package com.slouka.app.ui.views.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.slouka.app.R
import com.slouka.app.settings.AppLanguage

@Composable
internal fun LanguageSettings(language: AppLanguage, onLanguageChange: (AppLanguage) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.app_settings_language)

    GroupedList(count = 1) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(languageName(language)) },
            leadingContent = { Icon(Icons.Rounded.Language, contentDescription = null) },
            colors = GroupedListDefaults.itemColors(),
            modifier = Modifier.clickable { open = true }
        )
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                GroupedList(count = AppLanguage.entries.size, modifier = Modifier.verticalScroll(rememberScrollState()).selectableGroup()) { index ->
                    val item = AppLanguage.entries[index]
                    ListItem(
                        headlineContent = { Text(languageName(item)) },
                        trailingContent = { RadioButton(selected = language == item, onClick = null) },
                        colors = GroupedListDefaults.itemColors(),
                        modifier = Modifier.selectable(selected = language == item, role = Role.RadioButton) {
                            open = false
                            onLanguageChange(item)
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun languageName(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.SYSTEM -> R.string.app_settings_language_system
        AppLanguage.BELARUSIAN -> R.string.app_settings_language_belarusian
        AppLanguage.ENGLISH -> R.string.app_settings_language_english
    }
)
