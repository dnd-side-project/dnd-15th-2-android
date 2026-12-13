package com.qello.presentation.screen.main.share

import com.qello.presentation.model.UiMessage

sealed interface QuestionShareSideEffect {
    data class ShowSnackbar(val message: UiMessage) : QuestionShareSideEffect
}
