package com.qello.presentation.screen.main.setting

data class SettingUiState(
    val nickname: String = "",
    val profileImageUrl: String? = null,
    val isLocationConsented: Boolean = false,
    val showWithdrawDialog: Boolean = false,
    val isWithdrawing: Boolean = false,
)
