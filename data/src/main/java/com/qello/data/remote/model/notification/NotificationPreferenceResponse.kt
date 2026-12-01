package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

@Serializable
data class NotificationPreferenceResponse(
    val pushEnabled: Boolean,
    val quietHours: QuietHoursResponse? = null,
    val preferences: List<NotificationTypePreferenceResponse>,
    val inboxRecordingPolicy: String? = null,
)

/** 방해 금지 시간. start, end는 "22:00:00" 형식, zoneId는 IANA 시간대다. */
@Serializable
data class QuietHoursResponse(
    val start: String,
    val end: String,
    val zoneId: String,
)

@Serializable
data class NotificationTypePreferenceResponse(
    val type: String,
    val enabled: Boolean,
)
