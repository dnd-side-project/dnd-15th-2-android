package com.qello.presentation.screen.login.nickname

import com.qello.presentation.model.AgreementItem
import com.qello.presentation.model.UiMessage

data class NicknameUiState(
    val nickname: String = "",
    val profileImageUri: String? = null,
    val nicknameError: UiMessage? = null,
    val isSubmitting: Boolean = false,
    val isTermsSheetVisible: Boolean = false,
    val agreedItems: Set<AgreementItem> = emptySet(),
)
