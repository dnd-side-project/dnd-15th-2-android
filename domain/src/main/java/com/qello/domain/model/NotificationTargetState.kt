package com.qello.domain.model

/** 알림이 가리키는 글의 현재 상태. [AVAILABLE]일 때만 글을 열어볼 수 있다. */
enum class NotificationTargetState {
    AVAILABLE,
    EXPIRED,
    HIDDEN,
    BLOCKED,
    GONE,
    UNKNOWN,
}
