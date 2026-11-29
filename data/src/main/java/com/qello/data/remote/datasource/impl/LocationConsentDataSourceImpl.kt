package com.qello.data.remote.datasource.impl

import com.qello.data.remote.datasource.LocationConsentDataSource
import com.qello.data.remote.model.common.ApiResponse
import com.qello.data.remote.model.consent.LocationConsentRequest
import com.qello.data.remote.model.consent.LocationConsentResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject

class LocationConsentDataSourceImpl @Inject constructor(
    private val client: HttpClient,
) : LocationConsentDataSource {
    override suspend fun getCurrent(): LocationConsentResponse =
        client.get("location-consents/current").body<ApiResponse<LocationConsentResponse>>().data

    override suspend fun consent(request: LocationConsentRequest): LocationConsentResponse =
        client.post("location-consents") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<ApiResponse<LocationConsentResponse>>().data

    override suspend fun withdraw(): LocationConsentResponse =
        client.post("location-consents/withdrawals").body<ApiResponse<LocationConsentResponse>>().data
}
