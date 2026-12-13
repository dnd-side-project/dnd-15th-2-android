package com.qello.presentation.screen.main.sent.list

import com.qello.presentation.model.UiMessage

sealed interface SentQuestionListSideEffect {
    data class ShowSnackbar(val message: UiMessage) : SentQuestionListSideEffect
}
