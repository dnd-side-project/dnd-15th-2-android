package com.qello.presentation.screen.main.consent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.LocationConsentRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.LocationFeatureError
import com.qello.domain.result.toLocationFeatureError
import com.qello.presentation.mapper.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LocationConsentViewModel @Inject constructor(
    private val repository: LocationConsentRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LocationConsentUiState())
    val uiState: StateFlow<LocationConsentUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<LocationConsentSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<LocationConsentSideEffect> = _sideEffect.receiveAsFlow()

    init {
        viewModelScope.launch { refresh(closeIfConsented = true) }
    }

    fun onAgreeClick() {
        val state = _uiState.value
        val termsVersion = state.termsVersion ?: return
        if (!state.canAgree) return

        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            try {
                repository.agree(termsVersion)
                _sideEffect.send(LocationConsentSideEffect.Close)
            } catch (error: AppError) {
                _sideEffect.send(LocationConsentSideEffect.ShowSnackbar(error.toMessageRes()))
                when (error.toLocationFeatureError()) {
                    LocationFeatureError.TERMS_OUTDATED -> refresh(closeIfConsented = false)
                    LocationFeatureError.FEATURE_DISABLED,
                    LocationFeatureError.ACCOUNT_RESTRICTED,
                    -> _sideEffect.send(LocationConsentSideEffect.Close)
                    LocationFeatureError.CONSENT_REQUIRED, null -> Unit
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    private suspend fun refresh(closeIfConsented: Boolean) {
        _uiState.update { it.copy(isLoading = true) }
        try {
            val consent = repository.refresh()
            _uiState.update { it.copy(termsVersion = consent.currentTermsVersion, isLoading = false) }
            if (closeIfConsented && consent.consented) {
                _sideEffect.send(LocationConsentSideEffect.Close)
            }
        } catch (error: AppError) {
            _uiState.update { it.copy(isLoading = false) }
            _sideEffect.send(LocationConsentSideEffect.ShowSnackbar(error.toMessageRes()))
        }
    }
}
