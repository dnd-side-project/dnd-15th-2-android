package com.qello.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.UserAccount
import com.qello.domain.repository.UserAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import javax.inject.Inject

/** 어느 화면에 있든 계정 상태에 맞춰 흐름을 바꾸기 위해 계정을 지켜본다. */
@HiltViewModel
class AppViewModel @Inject constructor(
    userAccountRepository: UserAccountRepository,
) : ViewModel() {
    /** 아직 읽지 못했으면 null이다. */
    val account: StateFlow<UserAccount?> = userAccountRepository.userAccount
        .catch { e -> Timber.w(e, "계정 상태 구독 실패") }
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = null)
}
