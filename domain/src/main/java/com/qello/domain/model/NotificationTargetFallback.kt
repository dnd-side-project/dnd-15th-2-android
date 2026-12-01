package com.qello.domain.model

/** 원래 글로 갈 수 없을 때 대신 보낼 곳. */
enum class NotificationTargetFallback {
    NONE,
    FEED_HOME,
    INBOX,
}
