package com.qello.data.remote.datasource.impl

import com.qello.data.remote.datasource.AuthDataSource
import com.qello.data.remote.model.auth.RegisterDeviceRequest
import com.qello.data.remote.model.common.ApiResponse
import com.qello.data.remote.model.auth.RegisterDeviceResponse
import com.qello.data.remote.model.auth.WithdrawalResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject

class AuthDataSourceImpl @Inject constructor(
    private val client: HttpClient,
) : AuthDataSource {
    override suspend fun registerDevice(
        request: RegisterDeviceRequest,
    ): RegisterDeviceResponse = client.post("auth/devices") {
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body<ApiResponse<RegisterDeviceResponse>>().data

    override suspend fun requestWithdrawal(): WithdrawalResponse =
        client.post("users/me/withdrawal").body<ApiResponse<WithdrawalResponse>>().data

    override suspend fun cancelWithdrawal(): WithdrawalResponse =
        client.delete("users/me/withdrawal").body<ApiResponse<WithdrawalResponse>>().data
}
