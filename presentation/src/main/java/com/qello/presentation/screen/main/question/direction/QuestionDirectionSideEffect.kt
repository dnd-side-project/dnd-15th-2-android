package com.qello.presentation.screen.main.question.direction

import com.qello.presentation.model.UiMessage

sealed interface QuestionDirectionSideEffect {
    data object NavigateToComplete : QuestionDirectionSideEffect
    data class ShowSnackbar(val message: UiMessage) : QuestionDirectionSideEffect
}
