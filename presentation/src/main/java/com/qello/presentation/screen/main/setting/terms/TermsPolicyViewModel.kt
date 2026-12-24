package com.qello.presentation.screen.main.setting.terms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.TermsRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.screen.terms.TermsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

@HiltViewModel
class TermsPolicyViewModel @Inject constructor(
    private val termsRepository: TermsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<TermsUiState>(TermsUiState.Loading)
    val uiState: StateFlow<TermsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadTerms()
    }

    fun onRetryClick() = loadTerms()

    private fun loadTerms() {
        loadJob?.cancel()
        loadJob = termsRepository.getCurrentTerms()
            .asResult()
            .onEach { result ->
                _uiState.value = when (result) {
                    AppResult.Loading -> TermsUiState.Loading
                    is AppResult.Success -> TermsUiState.Success(result.data)
                    is AppResult.Error -> TermsUiState.Error
                }
            }
            .launchIn(viewModelScope)
    }
}
