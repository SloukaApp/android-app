package com.slouka.app.ui.screens.practice.model

import com.slouka.app.ui.UiText

internal data class PracticeFinishViewState(
    val isFinishing: Boolean = false,
    val error: UiText? = null
)
