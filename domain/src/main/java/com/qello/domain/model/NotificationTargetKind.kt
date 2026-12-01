package com.qello.domain.model

/** 알림이 가리키는 글의 종류. [NONE]이면 따로 가리키는 글이 없다. */
enum class NotificationTargetKind {
    DIRECTION_POST,
    ANSWER,
    NONE,
    UNKNOWN,
}
