package com.qello.domain.model

import java.time.LocalDate

/** 약관 문서 하나. [effectiveDate]는 약관 시행일이다. */
data class TermsDocument(
    val type: TermsType,
    val effectiveDate: LocalDate,
    val sections: List<TermsSection>,
)
