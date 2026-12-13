package com.qello.domain.model

/** 앱이 사용하는 오픈소스 라이브러리. [url]은 라이선스 원문 주소이고, 없으면 라이브러리 홈페이지 주소다. */
data class OpenSourceLibrary(
    val id: String,
    val name: String,
    val licenseName: String?,
    val url: String?,
)
