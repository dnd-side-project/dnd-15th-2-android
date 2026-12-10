package com.qello.presentation.screen.terms

import com.qello.presentation.model.TermsDetailUiModel

sealed interface TermsDetailUiState {
    data object Loading : TermsDetailUiState

    data class Success(val terms: TermsDetailUiModel) : TermsDetailUiState

    data object Error : TermsDetailUiState
}
