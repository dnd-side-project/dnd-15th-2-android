package com.qello.presentation.screen.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.AppBootstrap
import com.qello.domain.network.NetworkMonitor
import com.qello.domain.repository.AppBootstrapRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.timeout
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val BOOTSTRAP_TIMEOUT = 5.seconds

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val appBootstrapRepository: AppBootstrapRepository,
    private val userAccountRepository: UserAccountRepository,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SplashUiState>(SplashUiState.Loading)
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<SplashSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SplashSideEffect> = _sideEffect.receiveAsFlow()

    private val pendingGuides = ArrayDeque<SplashUiState>()

    /** 버전 정책을 확인하지 못해 진입을 막고 있다. 다시 확인하기 전에는 풀리지 않는다. */
    private var isCheckFailed = false

    /** 조회하는 사이에 연결이 복구됐다. 그 조회가 실패하면 복구를 놓치지 않도록 한 번 더 조회한다. */
    private var isNetworkRestored = false

    init {
        observeNetworkRestored()
        loadBootstrap()
    }

    fun onRetryClick() {
        recheckIfFailed()
    }

    fun onUpdateLaterClick() {
        val shown = _uiState.value as? SplashUiState.Update ?: return
        if (shown.update.isRequired) return
        showNextGuideAfter(shown)
    }

    fun onNoticeCloseClick(noticeId: Long) {
        val shown = shownNotice(noticeId) ?: return
        showNextGuideAfter(shown)
    }

    fun onNoticeHideClick(noticeId: Long) {
        val shown = shownNotice(noticeId) ?: return
        appBootstrapRepository.hideNotice(noticeId)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit
                    is AppResult.Success -> showNextGuideAfter(shown)
                    is AppResult.Error -> {
                        Timber.w(result.error, "공지를 숨기지 못했습니다: %d", noticeId)
                        showNextGuideAfter(shown)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeNetworkRestored() {
        networkMonitor.isOnline
            .drop(1)
            .filter { it }
            .onEach {
                isNetworkRestored = true
                recheckIfFailed()
            }
            .launchIn(viewModelScope)
    }

    private fun recheckIfFailed() {
        if (!isCheckFailed) return
        isCheckFailed = false
        // 저장된 정책으로 막고 있으면 다시 확인하는 동안에도 업데이트 안내를 유지한다
        if (_uiState.value == SplashUiState.LoadFailed) _uiState.value = SplashUiState.Loading
        loadBootstrap()
    }

    @OptIn(FlowPreview::class)
    private fun loadBootstrap() {
        isNetworkRestored = false
        appBootstrapRepository.getBootstrap()
            .asResult()
            .timeout(BOOTSTRAP_TIMEOUT)
            .catch { e ->
                if (e is TimeoutCancellationException) emit(AppResult.Error(AppError.Network(e))) else throw e
            }
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit
                    is AppResult.Success -> {
                        pendingGuides.addAll(result.data.toGuides())
                        showNextGuide()
                    }
                    is AppResult.Error -> {
                        Timber.w(result.error, "앱 시작 정보를 가져오지 못해 진입을 보류합니다.")
                        blockEntry()
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 저장된 정책으로 업데이트가 필수면 업데이트를, 아니면 다시 시도를 안내한다. */
    private fun blockEntry() {
        appBootstrapRepository.getSavedRequiredUpdate()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit
                    is AppResult.Success -> onCheckFailed(
                        result.data?.let { SplashUiState.Update(it) } ?: SplashUiState.LoadFailed,
                    )
                    is AppResult.Error -> {
                        Timber.w(result.error, "저장된 버전 정책을 읽지 못했습니다.")
                        onCheckFailed(SplashUiState.LoadFailed)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun onCheckFailed(blocked: SplashUiState) {
        _uiState.value = blocked
        isCheckFailed = true
        if (isNetworkRestored) recheckIfFailed()
    }

    private fun shownNotice(noticeId: Long): SplashUiState.NoticePopup? =
        (_uiState.value as? SplashUiState.NoticePopup)?.takeIf { it.notice.id == noticeId }

    private fun showNextGuideAfter(shown: SplashUiState) {
        if (_uiState.value == shown) showNextGuide()
    }

    private fun showNextGuide() {
        val next = pendingGuides.removeFirstOrNull()
        if (next != null) {
            _uiState.value = next
        } else {
            _uiState.value = SplashUiState.Loading
            checkRegistration()
        }
    }

    private fun checkRegistration() {
        userAccountRepository.isRegistered()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> {
                        if (result.data) {
                            navigateByWithdrawal()
                        } else {
                            clearAccountAndNavigateToLogin()
                        }
                    }

                    is AppResult.Error -> {
                        Timber.w(result.error, "가입 여부 확인 실패")
                        _sideEffect.send(SplashSideEffect.NavigateToLogin)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun navigateByWithdrawal() {
        userAccountRepository.userAccount
            .take(1)
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit

                    is AppResult.Success -> _sideEffect.send(
                        if (result.data.withdrawal != null) {
                            SplashSideEffect.NavigateToWithdrawalPending
                        } else {
                            SplashSideEffect.NavigateToMain
                        },
                    )

                    is AppResult.Error -> {
                        Timber.w(result.error, "탈퇴 유예 상태 확인 실패")
                        _sideEffect.send(SplashSideEffect.NavigateToMain)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 가입하지 않았는데 남아 있는 계정 정보를 지우고 로그인으로 보낸다. */
    private fun clearAccountAndNavigateToLogin() {
        userAccountRepository.clearAccount()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> Unit
                    is AppResult.Success -> _sideEffect.send(SplashSideEffect.NavigateToLogin)
                    is AppResult.Error -> {
                        Timber.w(result.error, "남은 계정 정보 삭제 실패")
                        _sideEffect.send(SplashSideEffect.NavigateToLogin)
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}

private fun AppBootstrap.toGuides(): List<SplashUiState> {
    val updateGuide = update?.let { SplashUiState.Update(it) }
    if (update?.isRequired == true) return listOfNotNull(updateGuide)
    return listOfNotNull(updateGuide) + notices.map { SplashUiState.NoticePopup(it) }
}
