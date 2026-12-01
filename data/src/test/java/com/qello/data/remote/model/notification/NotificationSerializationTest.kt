package com.qello.data.remote.model.notification

import com.qello.data.remote.model.common.ApiResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 앱의 Json 설정(NetworkModule)과 같은 조건에서 서버 JSON과 DTO가 맞는지 확인한다. */
class NotificationSerializationTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `알림 목록 응답을 읽고 nullable 필드가 빠져도 기본값 null로 받는다`() {
        val body = """
            {
              "status": "success",
              "data": {
                "notifications": [
                  {
                    "notificationId": 10,
                    "type": "ANSWER_RECEIVED",
                    "createdAt": "2026-11-24T14:08:29.123456Z",
                    "unread": true,
                    "target": { "kind": "NONE" }
                  }
                ],
                "nextCursor": { "createdAt": "2026-11-24T14:08:29.123456Z", "notificationId": 10 }
              },
              "timestamp": "2026-11-24T14:08:30Z"
            }
        """.trimIndent()

        val listing = json.decodeFromString<ApiResponse<NotificationListingResponse>>(body).data
        val card = listing.notifications.single()

        assertEquals(10L, card.notificationId)
        assertNull(card.readAt)
        assertNull(card.expiresAt)
        assertNull(card.target.id)
        assertNull(card.target.state)
        assertEquals(NotificationCursorResponse("2026-11-24T14:08:29.123456Z", 10L), listing.nextCursor)
    }

    @Test
    fun `마지막 쪽이면 nextCursor는 null이다`() {
        val body = """{ "data": { "notifications": [], "nextCursor": null } }"""

        val listing = json.decodeFromString<ApiResponse<NotificationListingResponse>>(body).data

        assertTrue(listing.notifications.isEmpty())
        assertNull(listing.nextCursor)
    }

    @Test
    fun `푸시 기기 요청에는 platform과 fid가 모두 들어간다`() {
        val encoded = json.encodeToJsonElement(PushDeviceRequest.serializer(), PushDeviceRequest(platform = "ANDROID", fid = "fid-1"))

        assertEquals(setOf("platform", "fid"), encoded.jsonObject.keys)
    }

    @Test
    fun `설정 교체 요청에는 필수 필드인 pushEnabled와 preferences가 들어간다`() {
        val request = UpdateNotificationPreferencesRequest(
            pushEnabled = false,
            quietHours = null,
            preferences = listOf(NotificationTypePreferenceRequest(type = "ANSWER_RECEIVED", enabled = true)),
        )

        val keys = json.encodeToJsonElement(UpdateNotificationPreferencesRequest.serializer(), request).jsonObject.keys

        assertTrue("pushEnabled" in keys)
        assertTrue("preferences" in keys)
    }
}
