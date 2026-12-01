package com.qello.data.mapper

import kotlin.enums.enumEntries

/**
 * 서버 enum 문자열을 이름이 같은 [E]로 바꾼다. 모르는 값이면 [default]를 돌려준다.
 * valueOf는 모르는 값에서 예외를 던져 앱이 죽으므로 쓰지 않는다.
 */
internal inline fun <reified E : Enum<E>> String.toEnumOrDefault(default: E): E =
    enumEntries<E>().firstOrNull { it.name == this } ?: default
