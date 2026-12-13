package com.qello.presentation.screen.main.received.detail

import com.qello.presentation.model.UiMessage

sealed interface ReceivedQuestionDetailSideEffect {
    data class ShowSnackbar(val message: UiMessage) : ReceivedQuestionDetailSideEffect
    data object AnswerSubmitted : ReceivedQuestionDetailSideEffect
    data object ReportSubmitted : ReceivedQuestionDetailSideEffect
    data object PostHidden : ReceivedQuestionDetailSideEffect
    data object HideUndone : ReceivedQuestionDetailSideEffect
}
