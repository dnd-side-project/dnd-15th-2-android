package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

@Serializable
data class NotificationDismissResponse(
    val dismissedCount: Int,
    val dismissedAt: String,
)
