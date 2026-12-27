package com.qello.domain.model

/**
 * 앱을 시작할 때 띄우는 팝업 공지.
 *
 * @property body 서버가 준 줄바꿈을 그대로 보여준다.
 * @property linkUrl 자세히 볼 https 주소. 없으면 null이다.
 */
data class Notice(
    val id: Long,
    val title: String,
    val body: String,
    val linkUrl: String?,
)
