package com.qello.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.AppUpdate
import com.qello.domain.model.UserAccount
import com.qello.domain.network.AppVersionMonitor
import com.qello.domain.repository.AppBootstrapRepository
import com.qello.domain.repository.UserAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import javax.inject.Inject

/** 어느 화면에 있든 계정 상태와 앱 지원 여부에 맞춰 흐름을 바꾸기 위해 둘을 지켜본다. */
@HiltViewModel
class AppViewModel @Inject constructor(
    userAccountRepository: UserAccountRepository,
    private val appBootstrapRepository: AppBootstrapRepository,
    appVersionMonitor: AppVersionMonitor,
) : ViewModel() {
    /** 아직 읽지 못했으면 null이다. */
    val account: StateFlow<UserAccount?> = userAccountRepository.userAccount
        .catch { e -> Timber.w(e, "계정 상태 구독 실패") }
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = null)

    private val _requiredUpdate = MutableStateFlow<AppUpdate?>(null)

    /** 사용 중에 앱 버전 지원이 끝나 안내할 필수 업데이트. 없으면 null이다. */
    val requiredUpdate: StateFlow<AppUpdate?> = _requiredUpdate.asStateFlow()

    init {
        appVersionMonitor.versionRejected
            .onEach { if (_requiredUpdate.value == null) _requiredUpdate.value = findRequiredUpdate() }
            .launchIn(viewModelScope)
    }

    /**
     * 저장된 정책은 앱을 시작할 때 받은 것이라 다시 조회한다.
     * 조회하지 못해 안내하지 못해도 서버가 요청을 계속 거절하며, 다음 거절 때 다시 시도한다.
     */
    private suspend fun findRequiredUpdate(): AppUpdate? =
        appBootstrapRepository.getBootstrap()
            .map { bootstrap -> bootstrap.update?.takeIf { it.isRequired } }
            .catch { e ->
                Timber.w(e, "버전 정책을 다시 조회하지 못해 저장된 정책을 씁니다.")
                emit(savedRequiredUpdate())
            }
            .first()

    private suspend fun savedRequiredUpdate(): AppUpdate? =
        appBootstrapRepository.getSavedRequiredUpdate()
            .catch { e ->
                Timber.w(e, "저장된 버전 정책을 읽지 못했습니다.")
                emit(null)
            }
            .first()
}
