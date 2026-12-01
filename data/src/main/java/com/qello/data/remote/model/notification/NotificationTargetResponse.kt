package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

@Serializable
data class NotificationTargetResponse(
    val navigable: Boolean,
    val reason: String? = null,
    val target: NotificationTargetSummaryResponse,
    val fallback: String,
)
