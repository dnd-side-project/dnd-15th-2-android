package com.qello.data.remote.datasource

import com.qello.data.remote.model.consent.LocationConsentRequest
import com.qello.data.remote.model.consent.LocationConsentResponse

interface LocationConsentDataSource {
    suspend fun getCurrent(): LocationConsentResponse

    suspend fun consent(request: LocationConsentRequest): LocationConsentResponse

    suspend fun withdraw(): LocationConsentResponse
}
