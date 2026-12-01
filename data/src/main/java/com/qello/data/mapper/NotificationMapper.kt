package com.qello.data.mapper

import com.qello.data.remote.model.notification.NotificationCardResponse
import com.qello.data.remote.model.notification.NotificationPreferenceResponse
import com.qello.data.remote.model.notification.NotificationTargetResponse
import com.qello.data.remote.model.notification.NotificationTargetSummaryResponse
import com.qello.data.remote.model.notification.NotificationTypePreferenceRequest
import com.qello.data.remote.model.notification.NotificationUnreadSignalResponse
import com.qello.data.remote.model.notification.QuietHoursRequest
import com.qello.data.remote.model.notification.UpdateNotificationPreferencesRequest
import com.qello.domain.model.NotificationCard
import com.qello.domain.model.NotificationPreference
import com.qello.domain.model.NotificationTarget
import com.qello.domain.model.NotificationTargetDecision
import com.qello.domain.model.NotificationTargetFallback
import com.qello.domain.model.NotificationTargetKind
import com.qello.domain.model.NotificationTargetState
import com.qello.domain.model.NotificationType
import com.qello.domain.model.NotificationUnreadSignal

internal fun NotificationCardResponse.toDomain(): NotificationCard = NotificationCard(
    id = notificationId,
    type = type.toEnumOrDefault(NotificationType.UNKNOWN),
    createdAt = createdAt,
    isUnread = unread,
    target = target.toDomain(),
    expiresAt = expiresAt,
)

internal fun NotificationTargetSummaryResponse.toDomain(): NotificationTarget = NotificationTarget(
    kind = kind.toEnumOrDefault(NotificationTargetKind.UNKNOWN),
    id = id,
    state = state?.toEnumOrDefault(NotificationTargetState.UNKNOWN),
)

internal fun NotificationTargetResponse.toDomain(): NotificationTargetDecision = NotificationTargetDecision(
    navigable = navigable,
    reason = reason?.toEnumOrDefault(NotificationTargetState.UNKNOWN),
    target = target.toDomain(),
    fallback = fallback.toEnumOrDefault(NotificationTargetFallback.NONE),
)

internal fun NotificationUnreadSignalResponse.toDomain(): NotificationUnreadSignal = NotificationUnreadSignal(
    hasUnseen = hasUnseen,
    unreadCount = unreadCount.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
)

internal fun NotificationPreferenceResponse.toDomain(): NotificationPreference = NotificationPreference(
    pushEnabled = pushEnabled,
)

/**
 * 받은 설정에서 [pushEnabled]만 바꾼 전체 교체 요청을 만든다.
 * 방해 금지 시간과 종류별 설정은 받은 값을 그대로 다시 보낸다.
 */
internal fun NotificationPreferenceResponse.toRequest(pushEnabled: Boolean): UpdateNotificationPreferencesRequest =
    UpdateNotificationPreferencesRequest(
        pushEnabled = pushEnabled,
        quietHours = quietHours?.let { QuietHoursRequest(start = it.start, end = it.end, zoneId = it.zoneId) },
        preferences = preferences.map { NotificationTypePreferenceRequest(type = it.type, enabled = it.enabled) },
    )
