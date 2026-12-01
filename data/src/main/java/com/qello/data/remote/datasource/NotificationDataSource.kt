package com.qello.data.remote.datasource

import com.qello.data.remote.model.notification.NotificationCardResponse
import com.qello.data.remote.model.notification.NotificationCursorResponse
import com.qello.data.remote.model.notification.NotificationDismissResponse
import com.qello.data.remote.model.notification.NotificationListingResponse
import com.qello.data.remote.model.notification.NotificationPreferenceResponse
import com.qello.data.remote.model.notification.NotificationSeenResponse
import com.qello.data.remote.model.notification.NotificationTargetResponse
import com.qello.data.remote.model.notification.NotificationUnreadSignalResponse
import com.qello.data.remote.model.notification.UpdateNotificationPreferencesRequest

interface NotificationDataSource {
    suspend fun getNotifications(cursor: NotificationCursorResponse?, limit: Int): NotificationListingResponse

    suspend fun dismissAll(): NotificationDismissResponse

    suspend fun getUnreadSignal(): NotificationUnreadSignalResponse

    suspend fun markSeen(): NotificationSeenResponse

    suspend fun markRead(notificationId: Long): NotificationCardResponse

    suspend fun checkTarget(notificationId: Long): NotificationTargetResponse

    suspend fun getPreference(): NotificationPreferenceResponse

    suspend fun updatePreference(request: UpdateNotificationPreferencesRequest): NotificationPreferenceResponse
}
