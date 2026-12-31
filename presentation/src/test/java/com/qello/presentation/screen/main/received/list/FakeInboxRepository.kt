package com.qello.presentation.screen.main.received.list

import com.qello.domain.model.InboxDetail
import com.qello.domain.model.InboxListing
import com.qello.domain.repository.InboxRepository
import kotlinx.coroutines.CompletableDeferred

/** 서버처럼 답변 여부와 관계없이 수신 목록 전체를 돌려준다. */
class FakeInboxRepository : InboxRepository {
    var listing = InboxListing(cards = emptyList(), chips = emptyList())
    /** 값이 있으면 완료될 때까지 목록 응답을 미룬다. */
    var gate: CompletableDeferred<Unit>? = null
    val requestedSegmentKeys = mutableListOf<String?>()

    override suspend fun getInbox(directionSegmentKey: String?): InboxListing {
        requestedSegmentKeys += directionSegmentKey
        gate?.await()
        return listing
    }

    override suspend fun getInboxDetail(postRecipientId: Long): InboxDetail = error("사용하지 않는다")

    override suspend fun submitAnswer(
        postRecipientId: Long,
        bodyText: String,
        mediaIds: List<Long>,
        idempotencyKey: String,
    ): Long = error("사용하지 않는다")

    override suspend fun skipInboxItem(postRecipientId: Long) = Unit

    override suspend fun undoSkipInboxItem(postRecipientId: Long) = Unit
}
