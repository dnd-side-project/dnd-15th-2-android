package com.qello.presentation.screen.terms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.TermsType
import com.qello.domain.repository.TermsRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.toUiModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel(assistedFactory = TermsDetailViewModel.Factory::class)
class TermsDetailViewModel @AssistedInject constructor(
    @Assisted type: TermsType,
    termsRepository: TermsRepository,
) : ViewModel() {
    val uiState: StateFlow<TermsDetailUiState> = termsRepository.getDocument(type)
        .asResult()
        .map { result ->
            when (result) {
                AppResult.Loading -> TermsDetailUiState.Loading
                is AppResult.Success -> TermsDetailUiState.Success(result.data.toUiModel())
                is AppResult.Error -> TermsDetailUiState.Error
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TermsDetailUiState.Loading,
        )

    @AssistedFactory
    interface Factory {
        fun create(type: TermsType): TermsDetailViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
