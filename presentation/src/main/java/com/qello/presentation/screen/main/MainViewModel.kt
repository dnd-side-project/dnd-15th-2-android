package com.qello.presentation.screen.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.UserAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val directionRepository: DirectionRepository,
    userAccountRepository: UserAccountRepository,
) : ViewModel() {
    private var hasUpdatedPresence = false

    init {
        // 탈퇴를 요청하면 서버가 위치를 지우므로, 철회하고 돌아왔을 때 다시 보낸다
        userAccountRepository.userAccount
            .filter { it.withdrawal != null }
            .onEach { hasUpdatedPresence = false }
            .catch { e -> Timber.w(e, "탈퇴 유예 상태 구독 실패") }
            .launchIn(viewModelScope)
    }

    fun onLocationObtained(latitude: Double, longitude: Double, accuracyMeters: Double) {
        if (hasUpdatedPresence) return
        hasUpdatedPresence = true

        viewModelScope.launch {
            directionRepository.updatePresence(
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = accuracyMeters,
            )
        }
    }
}
