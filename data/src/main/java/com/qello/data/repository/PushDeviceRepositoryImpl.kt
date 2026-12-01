package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.remote.datasource.PushDeviceDataSource
import com.qello.domain.repository.PushDeviceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class PushDeviceRepositoryImpl @Inject constructor(
    private val userPreferencesDataSource: UserPreferencesDataSource,
    private val pushDeviceDataSource: PushDeviceDataSource,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : PushDeviceRepository {
    override fun syncFid(): Flow<Unit> = flow {
        val fid = userPreferencesDataSource.getFid()
        if (fid != null && isLoggedIn()) {
            register(fid)
        }
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun onFidChanged(fid: String): Flow<Unit> = flow {
        userPreferencesDataSource.saveFid(fid)
        if (isLoggedIn() && fid != userPreferencesDataSource.getRegisteredFid()) {
            register(fid)
        }
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun revokeFid(): Flow<Unit> = flow {
        userPreferencesDataSource.getRegisteredFid()?.let { fid ->
            pushDeviceDataSource.revokeDevice(fid)
            userPreferencesDataSource.clearRegisteredFid()
        }
        emit(Unit)
    }.flowOn(ioDispatcher)

    private suspend fun isLoggedIn(): Boolean =
        userPreferencesDataSource.userAccount.first().userId != null

    private suspend fun register(fid: String) {
        pushDeviceDataSource.registerDevice(fid)
        userPreferencesDataSource.saveRegisteredFid(fid)
    }
}
