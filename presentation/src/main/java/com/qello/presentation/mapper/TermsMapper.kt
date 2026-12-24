package com.qello.presentation.mapper

import androidx.annotation.StringRes
import com.qello.domain.model.TermsType
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.AgreementItem

private const val CODE_TERMS_VERSION_MISMATCH = "AUT-APP-014"

/** 동의한 약관 버전이 서버의 현재 버전과 다르다는 에러. 약관을 다시 조회해 동의를 새로 받아야 한다. */
internal fun AppError.isTermsVersionMismatch(): Boolean =
    this is AppError.Server && code == CODE_TERMS_VERSION_MISMATCH

@StringRes
internal fun TermsType.toTitleRes(): Int = when (this) {
    TermsType.SERVICE -> R.string.terms_title_service
    TermsType.PRIVACY -> R.string.terms_title_privacy
    TermsType.LOCATION -> R.string.terms_title_location
}

@StringRes
internal fun AgreementItem.toTitleRes(): Int = when (this) {
    AgreementItem.SERVICE -> R.string.terms_title_service
    AgreementItem.PRIVACY -> R.string.terms_title_privacy
    AgreementItem.LOCATION -> R.string.terms_title_location
    AgreementItem.AGE_OVER_14 -> R.string.terms_agreement_age_over_14
}
