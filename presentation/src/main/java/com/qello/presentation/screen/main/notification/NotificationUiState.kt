package com.qello.presentation.screen.main.notification

data class NotificationPushUiState(
    val serverEnabled: Boolean = false,
    val permissionGranted: Boolean = false,
    val isLoaded: Boolean = false,
    val isLoadFailed: Boolean = false,
    val isUpdating: Boolean = false,
) {
    val isOn: Boolean
        get() = serverEnabled && permissionGranted
}

data class NotificationUiState(
    val push: NotificationPushUiState = NotificationPushUiState(),
    val isUnreadOnly: Boolean = false,
    val unreadCount: Int = 0,
    val isDismissing: Boolean = false,
    val isCheckingTarget: Boolean = false,
    val isDeleteDialogVisible: Boolean = false,
    val isPermissionSheetVisible: Boolean = false,
)
