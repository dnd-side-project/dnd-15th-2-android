package com.qello.presentation.screen.main

import androidx.annotation.StringRes

sealed interface MainSideEffect {
    data object NavigateToLocationConsent : MainSideEffect

    data class ShowSnackbar(@StringRes val message: Int) : MainSideEffect
}
