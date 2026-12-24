package com.qello.data.remote.datasource

import com.qello.data.remote.model.app.AppBootstrapResponse

interface AppDataSource {
    suspend fun getBootstrap(): AppBootstrapResponse
}
