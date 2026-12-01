package com.qello.presentation.screen.main.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.LocationConsentRepository
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.R
import com.qello.presentation.mapper.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val locationConsentRepository: LocationConsentRepository,
) : ViewModel() {
    private val showWithdrawDialog = MutableStateFlow(false)
    private val isWithdrawing = MutableStateFlow(false)

    val uiState: StateFlow<SettingUiState> = combine(
        profileRepository.profile,
        locationConsentRepository.consent,
        showWithdrawDialog,
        isWithdrawing,
    ) { profile, consent, showDialog, withdrawing ->
        SettingUiState(
            nickname = profile.nickname,
            profileImageUrl = profile.profileImageUrl,
            isLocationConsented = consent?.consented == true,
            showWithdrawDialog = showDialog,
            isWithdrawing = withdrawing,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingUiState(),
        )

    private val _sideEffect = Channel<SettingSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SettingSideEffect> = _sideEffect.receiveAsFlow()

    init {
        loadProfile()
        if (locationConsentRepository.consent.value == null) {
            suspend { locationConsentRepository.refresh() }
                .asFlow()
                .asResult()
                .launchIn(viewModelScope)
        }
    }

    fun onWithdrawClick() {
        showWithdrawDialog.value = true
    }

    fun onWithdrawDismiss() {
        showWithdrawDialog.value = false
    }

    fun onWithdrawConfirm() {
        if (isWithdrawing.value) return
        isWithdrawing.value = true

        viewModelScope.launch {
            try {
                locationConsentRepository.withdraw()
                showWithdrawDialog.value = false
                _sideEffect.send(SettingSideEffect.ShowSnackbar(R.string.setting_withdraw_success))
            } catch (error: AppError) {
                _sideEffect.send(SettingSideEffect.ShowSnackbar(error.toMessageRes()))
            } finally {
                isWithdrawing.value = false
            }
        }
    }

    private fun loadProfile() {
        suspend { profileRepository.refreshProfileIfStale() }
            .asFlow()
            .asResult()
            .onEach { result ->
                if (result is AppResult.Error) {
                    _sideEffect.send(SettingSideEffect.ShowSnackbar(result.error.toMessageRes()))
                }
            }
            .launchIn(viewModelScope)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
