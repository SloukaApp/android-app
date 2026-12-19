package com.slouka.app.ui.views.dialogs

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.slouka.app.R
import com.slouka.app.ui.views.decos.DialogHero

@Composable
internal fun SignOutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    allDevices: Boolean = false
) {
    SloukaAlertDialog(
        hero = if (allDevices) DialogHero.DEVICES else DialogHero.SIGN_OUT,
        title = if (allDevices) R.string.sign_out_all_title else R.string.sign_out_title,
        onDismiss = onDismiss,
        confirmLabel = if (allDevices) R.string.sessions_sign_out_all else R.string.account_menu_logout,
        onConfirm = onConfirm
    ) {
        Text(stringResource(if (allDevices) R.string.sign_out_all_message else R.string.sign_out_message))
    }
}
