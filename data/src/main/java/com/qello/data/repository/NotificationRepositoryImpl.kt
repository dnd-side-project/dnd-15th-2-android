package com.qello.data.repository

import androidx.paging.PagingData
import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.mapper.toDomain
import com.qello.data.mapper.toRequest
import com.qello.data.paging.CursorPage
import com.qello.data.paging.cursorPager
import com.qello.data.remote.datasource.NotificationDataSource
import com.qello.data.remote.model.notification.NotificationCursorResponse
import com.qello.domain.model.NotificationCard
import com.qello.domain.model.NotificationPreference
import com.qello.domain.model.NotificationTargetDecision
import com.qello.domain.model.NotificationUnreadSignal
import com.qello.domain.repository.NotificationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val notificationDataSource: NotificationDataSource,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : NotificationRepository {
    override fun getNotifications(): Flow<PagingData<NotificationCard>> =
        cursorPager<NotificationCursorResponse, NotificationCard> { cursor, loadSize ->
            withContext(ioDispatcher) {
                val response = notificationDataSource.getNotifications(cursor = cursor, limit = loadSize)
                CursorPage(
                    items = response.notifications.map { it.toDomain() },
                    nextCursor = response.nextCursor,
                )
            }
        }.flow

    override fun markRead(notificationId: Long): Flow<NotificationCard> = flow {
        emit(notificationDataSource.markRead(notificationId).toDomain())
    }.flowOn(ioDispatcher)

    override fun dismissAll(): Flow<Int> = flow {
        emit(notificationDataSource.dismissAll().dismissedCount)
    }.flowOn(ioDispatcher)

    override fun getUnreadSignal(): Flow<NotificationUnreadSignal> = flow {
        emit(notificationDataSource.getUnreadSignal().toDomain())
    }.flowOn(ioDispatcher)

    override fun markSeen(): Flow<Unit> = flow {
        notificationDataSource.markSeen()
        emit(Unit)
    }.flowOn(ioDispatcher)

    override fun checkTarget(notificationId: Long): Flow<NotificationTargetDecision> = flow {
        emit(notificationDataSource.checkTarget(notificationId).toDomain())
    }.flowOn(ioDispatcher)

    override fun getPreference(): Flow<NotificationPreference> = flow {
        emit(notificationDataSource.getPreference().toDomain())
    }.flowOn(ioDispatcher)

    override fun updatePushEnabled(enabled: Boolean): Flow<NotificationPreference> = flow {
        val current = notificationDataSource.getPreference()
        emit(notificationDataSource.updatePreference(current.toRequest(pushEnabled = enabled)).toDomain())
    }.flowOn(ioDispatcher)
}
