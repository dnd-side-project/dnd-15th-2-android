package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.app.AppVersionReader
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.mapper.toDomain
import com.qello.data.remote.datasource.AppDataSource
import com.qello.data.remote.model.app.VersionPolicyResponse
import com.qello.domain.model.AppBootstrap
import com.qello.domain.model.AppUpdate
import com.qello.domain.model.VersionPolicy
import com.qello.domain.repository.AppBootstrapRepository
import com.qello.domain.result.AppError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import timber.log.Timber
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
        val versionPolicy = response.versionPolicy?.toDomain()
        saveVersionPolicy(response.versionPolicy, versionPolicy)
        val currentVersion = appVersionReader.read()
        val hiddenNoticeIds = userPreferencesDataSource.getHiddenNoticeIds()
        emit(
            AppBootstrap(
                update = currentVersion?.let { versionPolicy?.updateFor(it) },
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

    override fun getSavedRequiredUpdate(): Flow<AppUpdate?> = flow {
        val currentVersion = appVersionReader.read()
        val update = currentVersion?.let { userPreferencesDataSource.getVersionPolicy()?.updateFor(it) }
        emit(update?.takeIf { it.isRequired })
    }.flowOn(ioDispatcher)

    override fun hideNotice(noticeId: Long): Flow<Unit> = flow {
        userPreferencesDataSource.addHiddenNoticeId(noticeId)
        emit(Unit)
    }.flowOn(ioDispatcher)

    /** 다음에 조회하지 못할 때 쓸 정책을 저장한다. 저장에 실패해도 방금 받은 정책으로 판단할 수 있으므로 계속한다. */
    private suspend fun saveVersionPolicy(response: VersionPolicyResponse?, policy: VersionPolicy?) {
        try {
            when {
                response == null -> userPreferencesDataSource.clearVersionPolicy()
                policy != null -> userPreferencesDataSource.saveVersionPolicy(policy)
                else -> Timber.w("버전 정책 형식이 잘못돼 저장된 정책을 그대로 둡니다.")
            }
        } catch (e: AppError.Local) {
            Timber.w(e, "버전 정책을 저장하지 못했습니다.")
        }
    }
}

private fun Throwable.isRetryable(): Boolean = this is AppError.Network || (this is AppError.Server && status == 503)
