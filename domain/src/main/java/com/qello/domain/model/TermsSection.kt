package com.qello.domain.model

/** 약관의 조항 하나. 제목 없이 본문만 있는 조항은 [title]이 null이다. */
data class TermsSection(
    val title: String?,
    val body: String,
)
