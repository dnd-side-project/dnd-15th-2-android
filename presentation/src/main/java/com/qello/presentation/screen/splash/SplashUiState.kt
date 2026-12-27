package com.qello.presentation.screen.splash

import com.qello.domain.model.AppUpdate
import com.qello.domain.model.Notice

sealed interface SplashUiState {
    data object Loading : SplashUiState

    data class Update(val update: AppUpdate) : SplashUiState

    data class NoticePopup(val notice: Notice) : SplashUiState
}
