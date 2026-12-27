package com.qello.presentation.screen.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.AppBootstrap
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
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.timeout
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val BOOTSTRAP_TIMEOUT = 5.seconds

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val appBootstrapRepository: AppBootstrapRepository,
    private val userAccountRepository: UserAccountRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SplashUiState>(SplashUiState.Loading)
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<SplashSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SplashSideEffect> = _sideEffect.receiveAsFlow()

    private val pendingGuides = ArrayDeque<SplashUiState>()

    init {
        loadBootstrap()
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

    @OptIn(FlowPreview::class)
    private fun loadBootstrap() {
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
                        Timber.w(result.error, "앱 시작 정보를 가져오지 못해 안내 없이 진입합니다.")
                        showNextGuide()
                    }
                }
            }
            .launchIn(viewModelScope)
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
        viewModelScope.launch {
            if (userAccountRepository.isRegistered()) {
                _sideEffect.send(SplashSideEffect.NavigateToMain)
            } else {
                userAccountRepository.clearAccount()
                _sideEffect.send(SplashSideEffect.NavigateToLogin)
            }
        }
    }
}

private fun AppBootstrap.toGuides(): List<SplashUiState> {
    val updateGuide = update?.let { SplashUiState.Update(it) }
    if (update?.isRequired == true) return listOfNotNull(updateGuide)
    return listOfNotNull(updateGuide) + notices.map { SplashUiState.NoticePopup(it) }
}
