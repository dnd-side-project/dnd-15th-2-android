package com.qello.presentation.screen.main.setting.profile

import com.qello.presentation.model.UiMessage

sealed interface ProfileEditSideEffect {
    data class ShowSnackbar(val message: UiMessage) : ProfileEditSideEffect
}
