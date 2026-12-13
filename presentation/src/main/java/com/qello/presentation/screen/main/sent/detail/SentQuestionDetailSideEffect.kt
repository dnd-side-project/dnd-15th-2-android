package com.qello.presentation.screen.main.sent.detail

import com.qello.presentation.model.UiMessage

sealed interface SentQuestionDetailSideEffect {
    data class ShowSnackbar(val message: UiMessage) : SentQuestionDetailSideEffect
    data object ReportSubmitted : SentQuestionDetailSideEffect
}
