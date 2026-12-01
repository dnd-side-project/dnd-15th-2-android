package com.qello.data.mapper

import com.qello.data.remote.model.consent.LocationConsentResponse
import com.qello.domain.model.LocationConsent

internal fun LocationConsentResponse.toDomain(): LocationConsent =
    LocationConsent(
        consented = consented,
        currentTermsVersion = currentTermsVersion,
    )
