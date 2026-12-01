package com.qello.domain.model

/** 알림 점 표시 여부([hasUnseen])와 안 읽은 알림 수. */
data class NotificationUnreadSignal(
    val hasUnseen: Boolean,
    val unreadCount: Int,
)
