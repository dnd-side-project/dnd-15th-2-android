package com.qello.data.remote.model.notification

import kotlinx.serialization.Serializable

/**
 * 알림 설정 전체 교체 요청. 부분 수정이 안 되므로 preferences는 6종을 정확히 한 번씩 담는다.
 * quietHours가 null이면 방해 금지 시간을 끈다.
 */
@Serializable
data class UpdateNotificationPreferencesRequest(
    val pushEnabled: Boolean,
    val quietHours: QuietHoursRequest? = null,
    val preferences: List<NotificationTypePreferenceRequest>,
)

@Serializable
data class QuietHoursRequest(
    val start: String,
    val end: String,
    val zoneId: String,
)

@Serializable
data class NotificationTypePreferenceRequest(
    val type: String,
    val enabled: Boolean,
)
