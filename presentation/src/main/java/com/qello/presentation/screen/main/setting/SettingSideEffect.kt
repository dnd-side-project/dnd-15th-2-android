package com.qello.presentation.screen.main.setting

import com.qello.presentation.model.UiMessage

sealed interface SettingSideEffect {
    data class ShowSnackbar(val message: UiMessage) : SettingSideEffect
}
