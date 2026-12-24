package com.qello.presentation.screen.login.nickname

import com.qello.presentation.model.AgreementItem
import com.qello.presentation.model.UiMessage
import com.qello.presentation.screen.terms.TermsUiState

data class NicknameUiState(
    val nickname: String = "",
    val profileImageUri: String? = null,
    val nicknameError: UiMessage? = null,
    val isSubmitting: Boolean = false,
    val isTermsSheetVisible: Boolean = false,
    val terms: TermsUiState = TermsUiState.Loading,
    val agreedItems: Set<AgreementItem> = emptySet(),
    /** 가입하는 사이에 약관이 바뀌어 다시 동의를 받는 중인지 여부 */
    val isTermsUpdated: Boolean = false,
)
