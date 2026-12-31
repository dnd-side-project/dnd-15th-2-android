package com.qello.presentation.screen.main.question.direction

import com.qello.presentation.model.UiMessage

sealed interface QuestionDirectionSideEffect {
    data class NavigateToComplete(val segmentKey: String) : QuestionDirectionSideEffect
    data class ShowSnackbar(val message: UiMessage) : QuestionDirectionSideEffect
}
