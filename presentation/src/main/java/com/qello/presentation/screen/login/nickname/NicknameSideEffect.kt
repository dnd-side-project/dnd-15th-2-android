package com.qello.presentation.screen.login.nickname

import com.qello.presentation.model.UiMessage

sealed interface NicknameSideEffect {
    data class NavigateToWelcome(val nickname: String) : NicknameSideEffect
    data class ShowSnackbar(val message: UiMessage) : NicknameSideEffect
}
