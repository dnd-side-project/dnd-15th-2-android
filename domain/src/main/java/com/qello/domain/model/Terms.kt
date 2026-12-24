package com.qello.domain.model

import java.time.LocalDate

/**
 * 서버가 알려준 시행 중인 약관.
 *
 * @property version 가입 요청에 그대로 보내는 값. 화면에는 보여주지 않는다.
 * @property effectiveDate 한국 시간 기준 시행일
 * @property url 약관 본문 주소. 아직 게시하지 않았으면 null이다.
 */
data class Terms(
    val type: TermsType,
    val version: String,
    val effectiveDate: LocalDate,
    val url: String?,
)
