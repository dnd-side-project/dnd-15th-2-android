package com.qello.domain.model

data class NotificationTargetDecision(
    val navigable: Boolean,
    val reason: NotificationTargetState?,
    val target: NotificationTarget,
    val fallback: NotificationTargetFallback,
)
