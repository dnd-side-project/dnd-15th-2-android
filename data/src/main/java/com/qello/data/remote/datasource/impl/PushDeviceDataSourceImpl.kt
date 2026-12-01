package com.qello.data.remote.datasource.impl

import com.qello.data.remote.datasource.PushDeviceDataSource
import com.qello.data.remote.model.notification.PushDeviceRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject

class PushDeviceDataSourceImpl @Inject constructor(
    private val client: HttpClient,
) : PushDeviceDataSource {
    override suspend fun registerDevice(fid: String) {
        client.post("notifications/devices") {
            contentType(ContentType.Application.Json)
            setBody(PushDeviceRequest(platform = PLATFORM_ANDROID, fid = fid))
        }
    }

    override suspend fun revokeDevice(fid: String) {
        client.post("notifications/devices/revoke") {
            contentType(ContentType.Application.Json)
            setBody(PushDeviceRequest(platform = PLATFORM_ANDROID, fid = fid))
        }
    }

    private companion object {
        const val PLATFORM_ANDROID = "ANDROID"
    }
}
