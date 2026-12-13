package com.qello.presentation.screen.main.question.compose

import com.qello.presentation.model.UiMessage

sealed interface QuestionComposeSideEffect {
    data class ShowSnackbar(val message: UiMessage) : QuestionComposeSideEffect
}
