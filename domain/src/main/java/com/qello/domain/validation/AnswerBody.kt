package com.qello.domain.validation

import java.text.Normalizer

/** 답변 본문 규칙. 앱과 서버의 글자 수가 어긋나지 않도록 서버와 같은 방식으로 다듬고 센다. */
object AnswerBody {
    const val MAX_LENGTH = 300

    /** NFC로 합치고 앞뒤 유니코드 공백을 뺀다. */
    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC).trim()

    /** 다듬은 뒤의 유니코드 코드 포인트 수. */
    fun length(text: String): Int = normalize(text).let { it.codePointCount(0, it.length) }
}
