package com.qello.presentation.screen.withdrawal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.isWithdrawalExpired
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
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class WithdrawalPendingViewModel @Inject constructor(
    private val userAccountRepository: UserAccountRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WithdrawalPendingUiState())
    val uiState: StateFlow<WithdrawalPendingUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<WithdrawalPendingSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<WithdrawalPendingSideEffect> = _sideEffect.receiveAsFlow()

    init {
        observeScheduledDeletion()
        checkDeleted()
    }

    /** 성공하면 유예 상태가 사라져 앱 전체가 메인으로 넘어간다. */
    fun onCancelWithdrawalClick() {
        if (_uiState.value.isLoading) return

        userAccountRepository.cancelWithdrawal()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> _uiState.update { it.copy(isLoading = true) }

                    // 이 ViewModel은 다음 탈퇴 때 다시 쓰이므로 상태를 되돌려 둔다
                    is AppResult.Success -> _uiState.update { it.copy(isLoading = false) }

                    is AppResult.Error -> if (result.error.isWithdrawalExpired()) {
                        _uiState.update { it.copy(isLoading = false, isExpired = true) }
                    } else {
                        _uiState.update { it.copy(isLoading = false) }
                        _sideEffect.send(WithdrawalPendingSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 다시 들어올 수 없는 계정이므로 남은 정보를 지우고 새로 시작하게 한다. */
    fun onExpiredConfirmClick() {
        if (!_uiState.value.isExpired) return

        userAccountRepository.clearAccount()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        _uiState.value = WithdrawalPendingUiState()
                        _sideEffect.send(WithdrawalPendingSideEffect.NavigateToLogin)
                    }

                    is AppResult.Error ->
                        _sideEffect.send(WithdrawalPendingSideEffect.ShowSnackbar(result.error.toUiMessage()))
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeScheduledDeletion() {
        userAccountRepository.userAccount
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> result.data.withdrawal?.let { withdrawal ->
                        _uiState.update { it.copy(scheduledDeletionAt = withdrawal.scheduledDeletionAt) }
                    }

                    is AppResult.Error -> Timber.w(result.error, "삭제 예정 시각을 읽지 못했습니다")
                }
            }
            .launchIn(viewModelScope)
    }

    /**
     * 이미 삭제된 계정인지 서버에 확인한다. 유예 중에도 프로필은 조회할 수 있고, 삭제됐으면 401이 온다.
     * 기기 시계는 틀릴 수 있어 삭제 예정 시각과 비교하지 않는다. 확인하지 못하면 철회를 시도할 수 있게 둔다.
     */
    private fun checkDeleted() {
        profileRepository.refreshProfileIfStale()
            .asResult()
            .onEach { result ->
                if (result is AppResult.Error && result.error.isWithdrawalExpired()) {
                    _uiState.update { it.copy(isExpired = true) }
                }
            }
            .launchIn(viewModelScope)
    }
}
