package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

@Serializable
data class NotificationSeenResponse(
    val seenAt: String,
)
