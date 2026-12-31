package com.qello.presentation.screen.withdrawal

import com.qello.presentation.model.UiMessage

sealed interface WithdrawalPendingSideEffect {
    data class ShowSnackbar(val message: UiMessage) : WithdrawalPendingSideEffect

    data object NavigateToLogin : WithdrawalPendingSideEffect
}
