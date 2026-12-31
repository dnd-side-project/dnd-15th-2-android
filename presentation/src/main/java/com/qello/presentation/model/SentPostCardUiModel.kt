package com.qello.presentation.model

import com.qello.domain.model.FeedMedia
import com.qello.presentation.common.CompassDirection

data class SentPostCardUiModel(
    val postId: Long,
    val questionText: String,
    val bodyText: String?,
    val media: List<FeedMedia>,
    val coarseRegionCode: String?,
    val direction: CompassDirection?,
    val localTimeLabel: String,
    val postedAtLabel: String,
    val expiresAt: String,
    val answerCount: Long,
    val reactionCount: Long,
    val unreadAnswerCount: Long,
)
