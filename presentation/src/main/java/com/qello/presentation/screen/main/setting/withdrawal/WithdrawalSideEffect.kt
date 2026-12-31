package com.qello.presentation.screen.main.setting.withdrawal

import com.qello.presentation.model.UiMessage

sealed interface WithdrawalSideEffect {
    data class ShowSnackbar(val message: UiMessage) : WithdrawalSideEffect
}
