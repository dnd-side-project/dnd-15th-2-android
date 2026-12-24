package com.qello.presentation.screen.terms

import com.qello.domain.model.Terms

sealed interface TermsUiState {
    data object Loading : TermsUiState

    data class Success(val terms: List<Terms>) : TermsUiState

    data object Error : TermsUiState
}
