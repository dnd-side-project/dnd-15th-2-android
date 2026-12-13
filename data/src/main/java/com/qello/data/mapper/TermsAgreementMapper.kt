package com.qello.data.mapper

import com.qello.data.remote.model.auth.TermsAgreementRequest
import com.qello.domain.model.TermsAgreement

internal fun TermsAgreement.toRequest(): TermsAgreementRequest = TermsAgreementRequest(
    termsType = type.name,
    termsVersion = version,
)
