package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.app.AppVersionReader
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.mapper.toDomain
import com.qello.data.remote.datasource.AppDataSource
import com.qello.domain.model.AppBootstrap
import com.qello.domain.repository.AppBootstrapRepository
import com.qello.domain.result.AppError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import javax.inject.Inject

private const val MAX_RETRY_COUNT = 2
private const val RETRY_DELAY_MILLIS = 500L

class AppBootstrapRepositoryImpl @Inject constructor(
    private val appDataSource: AppDataSource,
    private val appVersionReader: AppVersionReader,
    private val userPreferencesDataSource: UserPreferencesDataSource,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : AppBootstrapRepository {
    override fun getBootstrap(): Flow<AppBootstrap> = flow {
        val response = appDataSource.getBootstrap()
        val currentVersion = appVersionReader.read()
        val hiddenNoticeIds = userPreferencesDataSource.getHiddenNoticeIds()
        emit(
            AppBootstrap(
                update = currentVersion?.let { response.versionPolicy?.toDomain()?.updateFor(it) },
                notices = response.notices
                    .filterNot { it.id in hiddenNoticeIds }
                    .map { it.toDomain() },
            ),
        )
    }.retryWhen { cause, attempt ->
        val shouldRetry = cause.isRetryable() && attempt < MAX_RETRY_COUNT
        if (shouldRetry) delay(RETRY_DELAY_MILLIS)
        shouldRetry
    }.flowOn(ioDispatcher)

    override fun hideNotice(noticeId: Long): Flow<Unit> = flow {
        userPreferencesDataSource.addHiddenNoticeId(noticeId)
        emit(Unit)
    }.flowOn(ioDispatcher)
}

private fun Throwable.isRetryable(): Boolean = this is AppError.Network || (this is AppError.Server && status == 503)
