package com.qello.domain.model

/**
 * 알림함의 알림 한 줄. 문구는 서버가 주지 않으므로 [type]으로 화면에서 만든다.
 * 시각은 ISO-8601 문자열이다.
 */
data class NotificationCard(
    val id: Long,
    val type: NotificationType,
    val createdAt: String,
    val isUnread: Boolean,
    val target: NotificationTarget,
    val expiresAt: String?,
)
