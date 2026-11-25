package com.qello.domain.model

/** 알림이 가리키는 글의 요약. kind가 [NotificationTargetKind.NONE]이면 id와 state는 null이다. */
data class NotificationTarget(
    val kind: NotificationTargetKind,
    val id: Long?,
    val state: NotificationTargetState?,
)
