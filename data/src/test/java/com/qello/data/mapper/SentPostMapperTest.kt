package com.qello.data.mapper

import com.qello.data.remote.model.common.ApiResponse
import com.qello.data.remote.model.sentpost.SentPostDetailResponse
import com.qello.data.remote.model.sentpost.SentPostListingResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 앱의 Json 설정(NetworkModule)과 같은 조건에서 서버 JSON의 방향 값이 도메인까지 전달되는지 확인한다. */
class SentPostMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `목록과 상세 응답의 segmentKey를 도메인 모델로 넘긴다`() {
        val card = card(""""segmentKey": "NW",""")

        assertEquals("NW", listing(card).cards.single().toDomain().segmentKey)
        assertEquals("NW", detail(card).card.toDomain().segmentKey)
    }

    @Test
    fun `segmentKey가 null이거나 없는 이전 응답도 null로 받는다`() {
        assertNull(listing(card(""""segmentKey": null,""")).cards.single().toDomain().segmentKey)
        assertNull(listing(card("")).cards.single().toDomain().segmentKey)
    }

    private fun listing(card: String): SentPostListingResponse =
        json.decodeFromString<ApiResponse<SentPostListingResponse>>("""{ "data": { "cards": [$card] } }""").data

    private fun detail(card: String): SentPostDetailResponse =
        json.decodeFromString<ApiResponse<SentPostDetailResponse>>("""{ "data": { "card": $card } }""").data

    private fun card(segmentKeyField: String) = """
        {
          "postId": 1,
          "questionText": "질문",
          $segmentKeyField
          "submittedAt": "2026-12-31T06:00:00Z",
          "expiresAt": "2027-01-01T06:00:00Z",
          "answerCount": 0,
          "reactionCount": 0,
          "unreadAnswerCount": 0
        }
    """.trimIndent()
}
