package com.qello.presentation.screen.main.notification

import com.qello.domain.permission.PermissionChecker

class FakePermissionChecker(
    var notificationEnabled: Boolean = true,
) : PermissionChecker {
    override fun isLocationPermissionGranted(): Boolean = true

    override fun isNotificationPermissionGranted(): Boolean = notificationEnabled

    override fun isNotificationEnabled(): Boolean = notificationEnabled
}
