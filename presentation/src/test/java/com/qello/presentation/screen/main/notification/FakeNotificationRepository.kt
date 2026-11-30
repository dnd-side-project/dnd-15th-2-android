package com.qello.presentation.screen.main.notification

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.qello.domain.model.NotificationCard
import com.qello.domain.model.NotificationPreference
import com.qello.domain.model.NotificationTarget
import com.qello.domain.model.NotificationTargetDecision
import com.qello.domain.model.NotificationTargetFallback
import com.qello.domain.model.NotificationTargetKind
import com.qello.domain.model.NotificationUnreadSignal
import com.qello.domain.repository.NotificationRepository
import com.qello.domain.result.AppError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

class FakeNotificationRepository : NotificationRepository {
    var cards: List<NotificationCard> = emptyList()
    var preference = NotificationPreference(pushEnabled = true)
    var unreadSignal = NotificationUnreadSignal(hasUnseen = true, unreadCount = 3)
    var dismissedCount = 0
    var targetDecision = NotificationTargetDecision(
        navigable = true,
        reason = null,
        target = NotificationTarget(kind = NotificationTargetKind.DIRECTION_POST, id = 1L, state = null),
        fallback = NotificationTargetFallback.NONE,
    )

    var getPreferenceError: AppError? = null
    var markReadError: AppError? = null
    var dismissAllError: AppError? = null
    var updatePushEnabledError: AppError? = null

    /** null이 아니면 updatePushEnabled 응답을 complete될 때까지 붙잡아 둔다. (요청 중 상태 확인용) */
    var updatePushEnabledGate: CompletableDeferred<Unit>? = null

    val markReadCalls = mutableListOf<Long>()
    val updatePushEnabledCalls = mutableListOf<Boolean>()
    val checkTargetCalls = mutableListOf<Long>()
    var getPreferenceCount = 0
    var markSeenCount = 0
    var dismissAllCount = 0

    override fun getNotifications(): Flow<PagingData<NotificationCard>> = flowOf(
        PagingData.from(
            data = cards,
            sourceLoadStates = LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = false),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            ),
        ),
    )

    override fun markRead(notificationId: Long): Flow<NotificationCard> = flow {
        markReadCalls += notificationId
        markReadError?.let { throw it }
        emit(cards.first { it.id == notificationId }.copy(isUnread = false))
    }

    override fun dismissAll(): Flow<Int> = flow {
        dismissAllCount++
        dismissAllError?.let { throw it }
        emit(dismissedCount)
    }

    override fun getUnreadSignal(): Flow<NotificationUnreadSignal> = flowOf(unreadSignal)

    override fun markSeen(): Flow<Unit> = flow {
        markSeenCount++
        emit(Unit)
    }

    override fun checkTarget(notificationId: Long): Flow<NotificationTargetDecision> = flow {
        checkTargetCalls += notificationId
        emit(targetDecision)
    }

    override fun getPreference(): Flow<NotificationPreference> = flow {
        getPreferenceCount++
        getPreferenceError?.let { throw it }
        emit(preference)
    }

    override fun updatePushEnabled(enabled: Boolean): Flow<NotificationPreference> = flow {
        updatePushEnabledCalls += enabled
        updatePushEnabledGate?.await()
        updatePushEnabledError?.let { throw it }
        preference = NotificationPreference(pushEnabled = enabled)
        emit(preference)
    }
}
