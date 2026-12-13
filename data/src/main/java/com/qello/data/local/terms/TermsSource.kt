package com.qello.data.local.terms

import androidx.annotation.RawRes
import com.qello.data.R
import com.qello.domain.model.TermsType

@RawRes
internal fun TermsType.toRawResId(): Int = when (this) {
    TermsType.SERVICE -> R.raw.terms_service
    TermsType.PRIVACY -> R.raw.terms_privacy
    TermsType.LOCATION -> R.raw.terms_location
}
