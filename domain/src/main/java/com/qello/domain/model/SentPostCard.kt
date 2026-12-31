package com.qello.domain.model

data class SentPostCard(
    val postId: Long,
    val questionText: String,
    val bodyText: String?,
    val media: List<FeedMedia>,
    val coarseRegionCode: String?,
    /** 발송 당시 고른 방향 구간. 서버에 기록이 없으면 null이다. */
    val segmentKey: String?,
    val submittedAt: String,
    val expiresAt: String,
    val answerCount: Long,
    val reactionCount: Long,
    val unreadAnswerCount: Long,
)
