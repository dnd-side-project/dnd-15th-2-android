package com.qello.presentation.screen.splash

import com.qello.domain.model.AppBootstrap
import com.qello.domain.repository.AppBootstrapRepository
import com.qello.domain.result.AppError
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeAppBootstrapRepository : AppBootstrapRepository {
    var bootstrap = AppBootstrap(update = null, notices = emptyList())
    var error: AppError? = null
    var delayMillis = 0L
    val hiddenNoticeIds = mutableListOf<Long>()

    override fun getBootstrap(): Flow<AppBootstrap> = flow {
        delay(delayMillis)
        error?.let { throw it }
        emit(bootstrap)
    }

    override fun hideNotice(noticeId: Long): Flow<Unit> = flow {
        hiddenNoticeIds += noticeId
        emit(Unit)
    }
}
