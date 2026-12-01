package com.qello.presentation.screen.main.setting

import androidx.annotation.StringRes

sealed interface SettingSideEffect {
    data class ShowSnackbar(@StringRes val message: Int) : SettingSideEffect
}
