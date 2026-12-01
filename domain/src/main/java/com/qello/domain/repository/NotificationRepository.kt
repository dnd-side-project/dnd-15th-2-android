package com.qello.domain.repository

import androidx.paging.PagingData
import com.qello.domain.model.NotificationCard
import com.qello.domain.model.NotificationPreference
import com.qello.domain.model.NotificationTargetDecision
import com.qello.domain.model.NotificationUnreadSignal
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    /** 받은 알림을 최신순으로 페이지 단위로 가져온다. */
    fun getNotifications(): Flow<PagingData<NotificationCard>>

    /** 알림 하나를 읽음으로 바꾸고 바뀐 알림을 돌려준다. */
    fun markRead(notificationId: Long): Flow<NotificationCard>

    /** 알림함을 전부 지우고 지운 개수를 돌려준다. */
    fun dismissAll(): Flow<Int>

    /** 알림 점 표시 여부와 안 읽은 알림 수를 가져온다. */
    fun getUnreadSignal(): Flow<NotificationUnreadSignal>

    /** 알림함을 확인했다고 알려 알림 점을 끈다. */
    fun markSeen(): Flow<Unit>

    /** 알림이 가리키는 글로 지금 갈 수 있는지 확인한다. */
    fun checkTarget(notificationId: Long): Flow<NotificationTargetDecision>

    /** 푸시 알림 허용 여부를 가져온다. */
    fun getPreference(): Flow<NotificationPreference>

    /** 푸시 알림 허용 여부만 바꾸고 나머지 알림 설정은 그대로 둔다. */
    fun updatePushEnabled(enabled: Boolean): Flow<NotificationPreference>
}
