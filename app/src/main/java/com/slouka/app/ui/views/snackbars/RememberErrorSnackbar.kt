package com.slouka.app.ui.views.snackbars

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.slouka.app.ui.errors.ErrorViewState

@Composable
internal fun rememberErrorSnackbar(error: ErrorViewState?): SnackbarHostState {
    val host = remember { SnackbarHostState() }
    val message = error?.let { (it.description ?: it.title).resolve() }
    LaunchedEffect(error) {
        if (message != null) host.showSnackbar(message)
    }
    return host
}
