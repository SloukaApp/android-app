package com.slouka.app.ui.screens.practice

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.slouka.app.R
import com.slouka.app.ui.screens.practice.model.PracticeFinishViewState
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.decos.DialogHero
import com.slouka.app.ui.views.dialogs.SloukaAlertDialog

@Composable
internal fun PracticeFinishDialog(state: PracticeFinishViewState, onEvent: (PracticeViewEvent) -> Unit) {
    SloukaAlertDialog(
        hero = DialogHero.FINISH,
        title = R.string.practice_finish_title,
        onDismiss = { onEvent(PracticeViewEvent.DismissFinish) },
        confirmLabel = R.string.practice_finish,
        onConfirm = { onEvent(PracticeViewEvent.ConfirmFinish) },
        busy = state.isFinishing,
        error = state.error
    ) {
        Text(stringResource(R.string.practice_finish_message))
    }
}

@Preview
@Composable
private fun PracticeFinishDialogPreview() {
    SloukaTheme {
        PracticeFinishDialog(PracticeFinishViewState(), onEvent = {})
    }
}
