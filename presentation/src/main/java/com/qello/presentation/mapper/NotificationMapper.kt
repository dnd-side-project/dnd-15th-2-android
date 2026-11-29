package com.qello.presentation.mapper

import androidx.annotation.StringRes
import com.qello.domain.model.NotificationCard
import com.qello.domain.model.NotificationTargetKind
import com.qello.domain.model.NotificationTargetState
import com.qello.domain.model.NotificationType
import com.qello.presentation.R
import com.qello.presentation.model.NotificationItemUiModel
import com.qello.presentation.screen.main.notification.NotificationDestination
import java.time.Instant

internal fun NotificationCard.toUiModel(now: Instant): NotificationItemUiModel = NotificationItemUiModel(
    id = id,
    type = type,
    titleRes = type.toTitleRes(),
    descriptionRes = type.toDescriptionRes(),
    timeAgo = createdAt.toRelativeTimeLabel(now),
    isUnread = isUnread,
    hasTarget = target.kind != NotificationTargetKind.NONE,
)

@StringRes
internal fun NotificationType.toTitleRes(): Int = when (this) {
    NotificationType.DIRECTION_POST_RECEIVED -> R.string.notification_title_direction_post_received
    NotificationType.ANSWER_RECEIVED -> R.string.notification_title_answer_received
    NotificationType.ANSWER_REACTED -> R.string.notification_title_answer_reacted
    NotificationType.REPORT_RESOLVED -> R.string.notification_title_report_resolved
    NotificationType.QUESTION_PROPOSAL_REVIEWED -> R.string.notification_title_question_proposal_reviewed
    NotificationType.QUESTION_RECOMMENDED -> R.string.notification_title_question_recommended
    NotificationType.UNKNOWN -> R.string.notification_title_unknown
}

@StringRes
internal fun NotificationType.toDescriptionRes(): Int = when (this) {
    NotificationType.DIRECTION_POST_RECEIVED -> R.string.notification_description_direction_post_received
    NotificationType.ANSWER_RECEIVED -> R.string.notification_description_answer_received
    NotificationType.ANSWER_REACTED -> R.string.notification_description_answer_reacted
    NotificationType.REPORT_RESOLVED -> R.string.notification_description_report_resolved
    NotificationType.QUESTION_PROPOSAL_REVIEWED -> R.string.notification_description_question_proposal_reviewed
    NotificationType.QUESTION_RECOMMENDED -> R.string.notification_description_question_recommended
    NotificationType.UNKNOWN -> R.string.notification_description_unknown
}

/**
 * 알림 종류별 이동할 곳. null이면 이동하지 않는다.
 *
 * TODO: 서버가 상세 화면에 필요한 질문·답변 ID를 주지 않아 지금은 목록 화면으로 보낸다. ID가 생기면 상세 화면으로 바꾼다.
 */
internal fun NotificationType.toDestination(): NotificationDestination? = when (this) {
    NotificationType.DIRECTION_POST_RECEIVED -> NotificationDestination.ReceivedQuestionList
    NotificationType.ANSWER_RECEIVED -> NotificationDestination.SentQuestionList
    NotificationType.ANSWER_REACTED -> NotificationDestination.ReceivedQuestionList
    NotificationType.REPORT_RESOLVED -> NotificationDestination.ReportHistory
    NotificationType.QUESTION_PROPOSAL_REVIEWED -> NotificationDestination.QuestionSuggestList
    NotificationType.QUESTION_RECOMMENDED -> NotificationDestination.QuestionCompose
    NotificationType.UNKNOWN -> null
}

@StringRes
internal fun NotificationTargetState?.toUnavailableMessageRes(): Int = when (this) {
    NotificationTargetState.GONE -> R.string.notification_unavailable_gone
    NotificationTargetState.BLOCKED -> R.string.notification_unavailable_blocked
    NotificationTargetState.HIDDEN -> R.string.notification_unavailable_hidden
    NotificationTargetState.EXPIRED -> R.string.notification_unavailable_expired
    NotificationTargetState.AVAILABLE,
    NotificationTargetState.UNKNOWN,
    null,
    -> R.string.notification_unavailable_default
}
