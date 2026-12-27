package com.qello.domain.model

/**
 * 스플래시에서 안내할 업데이트와 팝업 공지.
 *
 * 약관은 넣지 않는다. 약관은 TermsRepository가 따로 조회한다.
 *
 * @property update 안내할 업데이트. 없으면 null이다.
 * @property notices 보여줄 공지. 서버가 준 순서를 그대로 따르고, 숨긴 공지는 이미 빠져 있다.
 */
data class AppBootstrap(
    val update: AppUpdate?,
    val notices: List<Notice>,
)
