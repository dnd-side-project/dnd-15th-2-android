package com.qello.presentation.mapper

import com.qello.domain.model.SentPostCard
import com.qello.presentation.common.CompassDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SentPostCardMapperTest {
    @Test
    fun `보낸 질문은 서버가 준 발송 당시 방향을 표시한다`() {
        assertEquals(CompassDirection.NORTH_WEST, card(segmentKey = "NW").toUiModel().direction)
    }

    @Test
    fun `서버에 방향 기록이 없으면 방향을 표시하지 않는다`() {
        assertNull(card(segmentKey = null).toUiModel().direction)
    }

    private fun card(segmentKey: String?) = SentPostCard(
        postId = 1L,
        questionText = "질문",
        bodyText = null,
        media = emptyList(),
        coarseRegionCode = "KR",
        segmentKey = segmentKey,
        submittedAt = "2026-12-31T06:00:00Z",
        expiresAt = "2027-01-01T06:00:00Z",
        answerCount = 0L,
        reactionCount = 0L,
        unreadAnswerCount = 0L,
    )
}
