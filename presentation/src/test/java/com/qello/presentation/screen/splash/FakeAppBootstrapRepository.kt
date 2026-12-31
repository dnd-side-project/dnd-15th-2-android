package com.qello.presentation.screen.splash

import com.qello.domain.model.AppBootstrap
import com.qello.domain.model.AppUpdate
import com.qello.domain.repository.AppBootstrapRepository
import com.qello.domain.result.AppError
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeAppBootstrapRepository : AppBootstrapRepository {
    var bootstrap = AppBootstrap(update = null, notices = emptyList())
    var error: AppError? = null
    var savedRequiredUpdate: AppUpdate? = null
    var delayMillis = 0L
    var bootstrapRequestCount = 0
    val hiddenNoticeIds = mutableListOf<Long>()

    override fun getBootstrap(): Flow<AppBootstrap> = flow {
        bootstrapRequestCount++
        delay(delayMillis)
        error?.let { throw it }
        emit(bootstrap)
    }

    override fun getSavedRequiredUpdate(): Flow<AppUpdate?> = flow { emit(savedRequiredUpdate) }

    override fun hideNotice(noticeId: Long): Flow<Unit> = flow {
        hiddenNoticeIds += noticeId
        emit(Unit)
    }
}
