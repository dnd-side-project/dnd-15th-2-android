package com.qello.domain.model

/**
 * 알림 종류. 서버가 새 종류를 추가해도 앱이 죽지 않도록 모르는 값은 [UNKNOWN]으로 받는다.
 */
enum class NotificationType {
    ANSWER_RECEIVED,
    ANSWER_REACTED,
    DIRECTION_POST_RECEIVED,
    REPORT_RESOLVED,
    QUESTION_PROPOSAL_REVIEWED,
    QUESTION_RECOMMENDED,
    UNKNOWN,
}
