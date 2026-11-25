package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

@Serializable
data class NotificationUnreadSignalResponse(
    val hasUnseen: Boolean,
    val unreadCount: Long,
    val seenAt: String? = null,
)
