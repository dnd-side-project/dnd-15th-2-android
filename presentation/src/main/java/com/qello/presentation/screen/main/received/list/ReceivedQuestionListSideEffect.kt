package com.qello.presentation.screen.main.received.list

import com.qello.presentation.model.UiMessage

sealed interface ReceivedQuestionListSideEffect {
    data class ShowSnackbar(val message: UiMessage) : ReceivedQuestionListSideEffect
    data object ReportSubmitted : ReceivedQuestionListSideEffect
    data class PostHidden(val postRecipientId: Long) : ReceivedQuestionListSideEffect
    data object HideUndone : ReceivedQuestionListSideEffect
}
