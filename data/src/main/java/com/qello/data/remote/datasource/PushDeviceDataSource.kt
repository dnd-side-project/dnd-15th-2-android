package com.qello.data.remote.datasource

interface PushDeviceDataSource {
    suspend fun registerDevice(fid: String)

    suspend fun revokeDevice(fid: String)
}
