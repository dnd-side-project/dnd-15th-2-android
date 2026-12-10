package com.qello.data.local.terms

import androidx.annotation.RawRes
import com.qello.data.R
import com.qello.domain.model.TermsType
import java.time.LocalDate

/** 약관 원문 파일(res/raw)과 시행일. */
internal data class TermsSource(
    @RawRes val rawResId: Int,
    val effectiveDate: LocalDate,
)

/**
 * 약관 종류별 원문 파일과 시행일. 약관을 바꿀 때는 이 함수와 res/raw의 파일만 고친다.
 * 지금 시행일은 임시 값(2026-12-10)이다. 약관 본문을 확정할 때 실제 시행일로 바꾼다.
 */
internal fun TermsType.toSource(): TermsSource = when (this) {
    TermsType.SERVICE -> TermsSource(rawResId = R.raw.terms_service, effectiveDate = TEMPORARY_EFFECTIVE_DATE)
    TermsType.PRIVACY -> TermsSource(rawResId = R.raw.terms_privacy, effectiveDate = TEMPORARY_EFFECTIVE_DATE)
    TermsType.LOCATION -> TermsSource(rawResId = R.raw.terms_location, effectiveDate = TEMPORARY_EFFECTIVE_DATE)
}

private val TEMPORARY_EFFECTIVE_DATE: LocalDate = LocalDate.of(2026, 12, 10)
