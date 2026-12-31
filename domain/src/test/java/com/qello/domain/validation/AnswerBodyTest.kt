package com.qello.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerBodyTest {
    @Test
    fun `앞뒤 유니코드 공백은 빼고 가운데 공백은 남긴다`() {
        assertEquals("비가  와요", AnswerBody.normalize(" \u3000\u00A0비가  와요\n\t"))
    }

    @Test
    fun `공백만 있으면 빈 글이 된다`() {
        assertEquals("", AnswerBody.normalize(" \u3000\n"))
    }

    @Test
    fun `자모로 나뉜 한글은 합쳐서 한 글자로 센다`() {
        assertEquals("한", AnswerBody.normalize("\u1112\u1161\u11AB"))
        assertEquals(1, AnswerBody.length("\u1112\u1161\u11AB"))
    }

    @Test
    fun `이모지는 코드 포인트로 센다`() {
        assertEquals(300, AnswerBody.length("😀".repeat(300)))
    }
}
