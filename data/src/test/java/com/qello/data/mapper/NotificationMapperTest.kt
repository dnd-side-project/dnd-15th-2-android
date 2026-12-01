package com.qello.data.mapper

import com.qello.data.remote.model.notification.NotificationCardResponse
import com.qello.data.remote.model.notification.NotificationPreferenceResponse
import com.qello.data.remote.model.notification.NotificationTargetResponse
import com.qello.data.remote.model.notification.NotificationTargetSummaryResponse
import com.qello.data.remote.model.notification.NotificationTypePreferenceRequest
import com.qello.data.remote.model.notification.NotificationTypePreferenceResponse
import com.qello.data.remote.model.notification.NotificationUnreadSignalResponse
import com.qello.data.remote.model.notification.QuietHoursRequest
import com.qello.data.remote.model.notification.QuietHoursResponse
import com.qello.domain.model.NotificationTargetFallback
import com.qello.domain.model.NotificationTargetKind
import com.qello.domain.model.NotificationTargetState
import com.qello.domain.model.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationMapperTest {
    @Test
    fun `알려진 종류와 상태는 이름이 같은 enum으로 바뀐다`() {
        val card = cardResponse(
            type = "ANSWER_RECEIVED",
            target = NotificationTargetSummaryResponse(kind = "DIRECTION_POST", id = 7L, state = "AVAILABLE"),
        ).toDomain()

        assertEquals(1L, card.id)
        assertEquals(NotificationType.ANSWER_RECEIVED, card.type)
        assertTrue(card.isUnread)
        assertEquals(NotificationTargetKind.DIRECTION_POST, card.target.kind)
        assertEquals(7L, card.target.id)
        assertEquals(NotificationTargetState.AVAILABLE, card.target.state)
        assertEquals("2026-11-24T14:08:29.123456Z", card.createdAt)
        assertEquals("2026-11-25T14:08:29Z", card.expiresAt)
    }

    @Test
    fun `모르는 종류와 상태는 UNKNOWN으로 받는다`() {
        val card = cardResponse(
            type = "NEW_TYPE",
            target = NotificationTargetSummaryResponse(kind = "NEW_KIND", id = 7L, state = "NEW_STATE"),
        ).toDomain()

        assertEquals(NotificationType.UNKNOWN, card.type)
        assertEquals(NotificationTargetKind.UNKNOWN, card.target.kind)
        assertEquals(NotificationTargetState.UNKNOWN, card.target.state)
    }

    @Test
    fun `가리키는 글이 없으면 id와 state는 null이다`() {
        val target = NotificationTargetSummaryResponse(kind = "NONE", id = null, state = null).toDomain()

        assertEquals(NotificationTargetKind.NONE, target.kind)
        assertNull(target.id)
        assertNull(target.state)
    }

    @Test
    fun `갈 수 없는 글이면 이유와 대체 목적지를 담는다`() {
        val decision = NotificationTargetResponse(
            navigable = false,
            reason = "GONE",
            target = NotificationTargetSummaryResponse(kind = "ANSWER", id = 3L, state = "GONE"),
            fallback = "FEED_HOME",
        ).toDomain()

        assertFalse(decision.navigable)
        assertEquals(NotificationTargetState.GONE, decision.reason)
        assertEquals(NotificationTargetFallback.FEED_HOME, decision.fallback)
    }

    @Test
    fun `이유가 없으면 null, 모르는 대체 목적지는 NONE으로 받는다`() {
        val decision = NotificationTargetResponse(
            navigable = true,
            reason = null,
            target = NotificationTargetSummaryResponse(kind = "ANSWER", id = 3L, state = "AVAILABLE"),
            fallback = "NEW_FALLBACK",
        ).toDomain()

        assertNull(decision.reason)
        assertEquals(NotificationTargetFallback.NONE, decision.fallback)
    }

    @Test
    fun `안 읽은 알림 수는 Int 범위로 맞춘다`() {
        val normal = NotificationUnreadSignalResponse(hasUnseen = true, unreadCount = 3L).toDomain()
        val huge = NotificationUnreadSignalResponse(hasUnseen = false, unreadCount = Long.MAX_VALUE).toDomain()

        assertTrue(normal.hasUnseen)
        assertEquals(3, normal.unreadCount)
        assertEquals(Int.MAX_VALUE, huge.unreadCount)
    }

    @Test
    fun `설정 교체 요청은 pushEnabled만 바꾸고 나머지는 그대로 보낸다`() {
        val response = preferenceResponse(
            pushEnabled = true,
            quietHours = QuietHoursResponse(start = "22:00:00", end = "07:00:00", zoneId = "Asia/Seoul"),
        )

        val request = response.toRequest(pushEnabled = false)

        assertFalse(request.pushEnabled)
        assertEquals(QuietHoursRequest(start = "22:00:00", end = "07:00:00", zoneId = "Asia/Seoul"), request.quietHours)
        assertEquals(
            response.preferences.map { NotificationTypePreferenceRequest(type = it.type, enabled = it.enabled) },
            request.preferences,
        )
    }

    @Test
    fun `방해 금지 시간이 없으면 요청에도 null로 보낸다`() {
        val request = preferenceResponse(pushEnabled = false, quietHours = null).toRequest(pushEnabled = true)

        assertTrue(request.pushEnabled)
        assertNull(request.quietHours)
        assertEquals(6, request.preferences.size)
    }

    private fun cardResponse(
        type: String,
        target: NotificationTargetSummaryResponse,
    ) = NotificationCardResponse(
        notificationId = 1L,
        type = type,
        createdAt = "2026-11-24T14:08:29.123456Z",
        readAt = null,
        unread = true,
        target = target,
        expiresAt = "2026-11-25T14:08:29Z",
    )

    private fun preferenceResponse(
        pushEnabled: Boolean,
        quietHours: QuietHoursResponse?,
    ) = NotificationPreferenceResponse(
        pushEnabled = pushEnabled,
        quietHours = quietHours,
        preferences = listOf(
            NotificationTypePreferenceResponse(type = "ANSWER_RECEIVED", enabled = true),
            NotificationTypePreferenceResponse(type = "ANSWER_REACTED", enabled = true),
            NotificationTypePreferenceResponse(type = "DIRECTION_POST_RECEIVED", enabled = false),
            NotificationTypePreferenceResponse(type = "REPORT_RESOLVED", enabled = true),
            NotificationTypePreferenceResponse(type = "QUESTION_PROPOSAL_REVIEWED", enabled = false),
            NotificationTypePreferenceResponse(type = "QUESTION_RECOMMENDED", enabled = true),
        ),
        inboxRecordingPolicy = "ALWAYS_RECORD",
    )
}
