package com.qello.presentation.screen.login.nickname

import com.qello.domain.validation.NicknameError
import com.qello.presentation.model.AgreementItem

data class NicknameUiState(
    val nickname: String = "",
    val profileImageUri: String? = null,
    val nicknameError: NicknameError? = null,
    val isSubmitting: Boolean = false,
    val isTermsSheetVisible: Boolean = false,
    val agreedItems: Set<AgreementItem> = emptySet(),
)
