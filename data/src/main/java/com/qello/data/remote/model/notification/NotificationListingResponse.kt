package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

@Serializable
data class NotificationListingResponse(
    val notifications: List<NotificationCardResponse>,
    val nextCursor: NotificationCursorResponse? = null,
)

@Serializable
data class NotificationCursorResponse(
    val createdAt: String,
    val notificationId: Long,
)

@Serializable
data class NotificationCardResponse(
    val notificationId: Long,
    val type: String,
    val createdAt: String,
    val readAt: String? = null,
    val unread: Boolean,
    val target: NotificationTargetSummaryResponse,
    val expiresAt: String? = null,
)

@Serializable
data class NotificationTargetSummaryResponse(
    val kind: String,
    val id: Long? = null,
    val state: String? = null,
)
