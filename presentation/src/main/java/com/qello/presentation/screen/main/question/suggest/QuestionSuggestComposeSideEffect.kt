package com.qello.presentation.screen.main.question.suggest

import com.qello.presentation.model.UiMessage

sealed interface QuestionSuggestComposeSideEffect {
    data object NavigateToComplete : QuestionSuggestComposeSideEffect
    data class ShowSnackbar(val message: UiMessage) : QuestionSuggestComposeSideEffect
}
