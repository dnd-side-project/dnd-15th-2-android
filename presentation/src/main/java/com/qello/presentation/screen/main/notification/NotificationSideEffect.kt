package com.qello.presentation.screen.main.notification

import com.qello.presentation.model.UiMessage

sealed interface NotificationSideEffect {
    data class ShowSnackbar(val message: UiMessage) : NotificationSideEffect

    data class NavigateTo(val destination: NotificationDestination) : NotificationSideEffect

    /** 전체 삭제 후 목록을 처음부터 다시 불러온다. */
    data object RefreshNotifications : NotificationSideEffect

    data object RequestNotificationPermission : NotificationSideEffect

    data object OpenNotificationSettings : NotificationSideEffect
}
