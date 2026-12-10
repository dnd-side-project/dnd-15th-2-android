package com.qello.presentation.mapper

import androidx.annotation.StringRes
import com.qello.domain.model.TermsType
import com.qello.presentation.R

@StringRes
internal fun TermsType.toTitleRes(): Int = when (this) {
    TermsType.SERVICE -> R.string.terms_title_service
    TermsType.PRIVACY -> R.string.terms_title_privacy
    TermsType.LOCATION -> R.string.terms_title_location
}
