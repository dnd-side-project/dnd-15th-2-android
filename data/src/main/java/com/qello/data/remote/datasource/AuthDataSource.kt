package com.qello.data.remote.datasource

import com.qello.data.remote.model.auth.RegisterDeviceRequest
import com.qello.data.remote.model.auth.RegisterDeviceResponse
import com.qello.data.remote.model.auth.WithdrawalResponse

interface AuthDataSource {
    suspend fun registerDevice(request: RegisterDeviceRequest): RegisterDeviceResponse

    suspend fun requestWithdrawal(): WithdrawalResponse

    suspend fun cancelWithdrawal(): WithdrawalResponse
}
