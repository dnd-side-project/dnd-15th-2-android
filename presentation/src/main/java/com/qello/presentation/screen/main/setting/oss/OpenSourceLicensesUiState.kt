package com.qello.presentation.screen.main.setting.oss

import com.qello.domain.model.OpenSourceLibrary

sealed interface OpenSourceLicensesUiState {
    data object Loading : OpenSourceLicensesUiState

    data class Success(val libraries: List<OpenSourceLibrary>) : OpenSourceLicensesUiState

    data object Error : OpenSourceLicensesUiState
}
