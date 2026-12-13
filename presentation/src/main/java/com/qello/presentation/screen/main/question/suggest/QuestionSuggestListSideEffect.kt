package com.qello.presentation.screen.main.question.suggest

import com.qello.presentation.model.UiMessage

sealed interface QuestionSuggestListSideEffect {
    data class ShowSnackbar(val message: UiMessage) : QuestionSuggestListSideEffect
}
