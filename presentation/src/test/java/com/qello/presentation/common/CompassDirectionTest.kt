package com.qello.presentation.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CompassDirectionTest {
    @Test
    fun `서버의 8방향 키를 각각 같은 방향으로 바꾼다`() {
        val keys = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

        assertEquals(CompassDirection.entries, keys.map(CompassDirection::fromSegmentKey))
    }

    @Test
    fun `값이 없거나 모르는 키면 임의의 방향을 고르지 않는다`() {
        assertNull(CompassDirection.fromSegmentKey(null))
        assertNull(CompassDirection.fromSegmentKey(""))
        assertNull(CompassDirection.fromSegmentKey("NNW"))
    }
}
