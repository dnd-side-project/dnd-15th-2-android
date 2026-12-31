package com.qello.presentation.screen.splash

import com.qello.domain.model.AppUpdate
import com.qello.domain.model.Notice

sealed interface SplashUiState {
    data object Loading : SplashUiState

    data class Update(val update: AppUpdate) : SplashUiState

    /** 이 버전을 계속 쓸 수 있는지 확인하지 못했다. 다시 확인하기 전에는 들어갈 수 없다. */
    data object LoadFailed : SplashUiState

    data class NoticePopup(val notice: Notice) : SplashUiState
}
