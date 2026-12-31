package com.qello.presentation.screen.main.setting.withdrawal

data class WithdrawalUiState(
    val isNoticeConfirmed: Boolean = false,
    val isLoading: Boolean = false,
) {
    val canWithdraw: Boolean
        get() = isNoticeConfirmed && !isLoading
}
