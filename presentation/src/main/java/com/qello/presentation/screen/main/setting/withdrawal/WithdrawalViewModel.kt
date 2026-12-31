package com.qello.presentation.screen.main.setting.withdrawal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class WithdrawalViewModel @Inject constructor(
    private val userAccountRepository: UserAccountRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WithdrawalUiState())
    val uiState: StateFlow<WithdrawalUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<WithdrawalSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<WithdrawalSideEffect> = _sideEffect.receiveAsFlow()

    fun onNoticeConfirmedChange(isConfirmed: Boolean) {
        _uiState.update { it.copy(isNoticeConfirmed = isConfirmed) }
    }

    /** 성공하면 계정이 유예 상태로 바뀌어 앱 전체가 유예 화면으로 넘어간다. 그때까지 로딩을 유지한다. */
    fun onWithdrawConfirm() {
        if (!_uiState.value.canWithdraw) return

        userAccountRepository.requestWithdrawal()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> _uiState.update { it.copy(isLoading = true) }

                    is AppResult.Success -> Unit

                    is AppResult.Error -> {
                        _uiState.update { it.copy(isLoading = false) }
                        _sideEffect.send(WithdrawalSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
