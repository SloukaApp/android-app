package com.slouka.app.ui.screens.practice.model

import com.slouka.app.ui.errors.ErrorViewState

internal data class PracticeFinishViewState(
    val isFinishing: Boolean = false,
    val error: ErrorViewState? = null
)
