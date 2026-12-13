package com.qello.presentation.screen.main.setting.oss

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.OpenSourceLicenseRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class OpenSourceLicensesViewModel @Inject constructor(
    openSourceLicenseRepository: OpenSourceLicenseRepository,
) : ViewModel() {
    val uiState: StateFlow<OpenSourceLicensesUiState> = openSourceLicenseRepository.getLibraries()
        .asResult()
        .map { result ->
            when (result) {
                AppResult.Loading -> OpenSourceLicensesUiState.Loading
                is AppResult.Success -> OpenSourceLicensesUiState.Success(result.data)
                is AppResult.Error -> OpenSourceLicensesUiState.Error
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = OpenSourceLicensesUiState.Loading,
        )
}
