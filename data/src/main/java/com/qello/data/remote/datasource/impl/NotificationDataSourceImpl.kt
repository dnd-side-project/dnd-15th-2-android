package com.qello.data.remote.datasource.impl

import com.qello.data.remote.datasource.NotificationDataSource
import com.qello.data.remote.model.common.ApiResponse
import com.qello.data.remote.model.notification.NotificationCardResponse
import com.qello.data.remote.model.notification.NotificationCursorResponse
import com.qello.data.remote.model.notification.NotificationDismissResponse
import com.qello.data.remote.model.notification.NotificationListingResponse
import com.qello.data.remote.model.notification.NotificationPreferenceResponse
import com.qello.data.remote.model.notification.NotificationSeenResponse
import com.qello.data.remote.model.notification.NotificationTargetResponse
import com.qello.data.remote.model.notification.NotificationUnreadSignalResponse
import com.qello.data.remote.model.notification.UpdateNotificationPreferencesRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject

class NotificationDataSourceImpl @Inject constructor(
    private val client: HttpClient,
) : NotificationDataSource {
    override suspend fun getNotifications(
        cursor: NotificationCursorResponse?,
        limit: Int,
    ): NotificationListingResponse = client.get("notifications") {
        cursor?.let {
            parameter("cursorCreatedAt", it.createdAt)
            parameter("cursorNotificationId", it.notificationId)
        }
        parameter("limit", limit)
    }.body<ApiResponse<NotificationListingResponse>>().data

    override suspend fun dismissAll(): NotificationDismissResponse =
        client.delete("notifications").body<ApiResponse<NotificationDismissResponse>>().data

    override suspend fun getUnreadSignal(): NotificationUnreadSignalResponse =
        client.get("notifications/unread-count").body<ApiResponse<NotificationUnreadSignalResponse>>().data

    override suspend fun markSeen(): NotificationSeenResponse =
        client.put("notifications/seen").body<ApiResponse<NotificationSeenResponse>>().data

    override suspend fun markRead(notificationId: Long): NotificationCardResponse =
        client.put("notifications/$notificationId/read").body<ApiResponse<NotificationCardResponse>>().data

    override suspend fun checkTarget(notificationId: Long): NotificationTargetResponse =
        client.get("notifications/$notificationId/target").body<ApiResponse<NotificationTargetResponse>>().data

    override suspend fun getPreference(): NotificationPreferenceResponse =
        client.get("notifications/preferences").body<ApiResponse<NotificationPreferenceResponse>>().data

    override suspend fun updatePreference(
        request: UpdateNotificationPreferencesRequest,
    ): NotificationPreferenceResponse = client.put("notifications/preferences") {
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body<ApiResponse<NotificationPreferenceResponse>>().data
}
