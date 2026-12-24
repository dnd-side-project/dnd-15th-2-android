package com.qello.data.remote.datasource.impl

import com.qello.data.remote.datasource.AppDataSource
import com.qello.data.remote.model.app.AppBootstrapResponse
import com.qello.data.remote.model.common.ApiResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import javax.inject.Inject

class AppDataSourceImpl @Inject constructor(
    private val client: HttpClient,
) : AppDataSource {
    override suspend fun getBootstrap(): AppBootstrapResponse = client.get("app/bootstrap") {
        parameter("platform", "ANDROID")
    }.body<ApiResponse<AppBootstrapResponse>>().data
}
