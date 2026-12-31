package com.qello.presentation.screen.main.received.list

import com.qello.domain.model.Answer
import com.qello.domain.model.DirectionChip
import com.qello.domain.model.InboxCard
import com.qello.domain.model.InboxListing
import com.qello.domain.model.PostReaction
import com.qello.domain.model.PostRecipientStatus
import com.qello.domain.model.ReportReason
import com.qello.domain.model.ReportReceipt
import com.qello.domain.repository.DirectionRepository
import com.qello.presentation.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReceivedQuestionListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val inboxRepository = FakeInboxRepository()

    private fun TestScope.createViewModel(): ReceivedQuestionListViewModel {
        val viewModel = ReceivedQuestionListViewModel(inboxRepository, UnusedDirectionRepository)
        // uiState는 구독자가 있을 때만 갱신된다.
        viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        return viewModel
    }

    private val ReceivedQuestionListViewModel.cardIds: List<Long>
        get() = uiState.value.cards.map { it.postRecipientId }

    @Test
    fun `토글이 꺼져 있으면 미답변 글만 보여준다`() = runTest {
        inboxRepository.listing = mixedListing()

        assertEquals(listOf(1L, 3L), createViewModel().cardIds)
    }

    @Test
    fun `토글을 켜면 내가 답변한 글만 보여준다`() = runTest {
        inboxRepository.listing = mixedListing()
        val viewModel = createViewModel()

        viewModel.onAnsweredOnlyToggled()

        assertEquals(listOf(2L), viewModel.cardIds)
    }

    @Test
    fun `토글을 다시 끄면 미답변 글이 돌아온다`() = runTest {
        inboxRepository.listing = mixedListing()
        val viewModel = createViewModel()

        viewModel.onAnsweredOnlyToggled()
        viewModel.onAnsweredOnlyToggled()

        assertEquals(listOf(1L, 3L), viewModel.cardIds)
    }

    @Test
    fun `다른 사람만 답변한 글은 미답변으로 본다`() = runTest {
        inboxRepository.listing = InboxListing(
            cards = listOf(card(id = 1, status = PostRecipientStatus.OPENED, answerCount = 5)),
            chips = listOf(EAST),
        )
        val viewModel = createViewModel()
        assertEquals(listOf(1L), viewModel.cardIds)

        viewModel.onAnsweredOnlyToggled()

        assertTrue(viewModel.cardIds.isEmpty())
    }

    @Test
    fun `토글을 바꿔도 고른 방향으로 조회하고 답변 상태로 거른다`() = runTest {
        inboxRepository.listing = mixedListing()
        val viewModel = createViewModel()

        viewModel.onSegmentSelected(EAST.segmentKey)
        viewModel.onAnsweredOnlyToggled()

        assertEquals(EAST.segmentKey, viewModel.uiState.value.selectedSegmentKey)
        assertEquals(EAST.segmentKey, inboxRepository.requestedSegmentKeys.last())
        assertEquals(listOf(2L), viewModel.cardIds)
    }

    @Test
    fun `모두 답변해 칩이 비어도 답변 토글로 글을 볼 수 있다`() = runTest {
        inboxRepository.listing = InboxListing(
            cards = listOf(card(id = 2, status = PostRecipientStatus.ANSWERED)),
            chips = emptyList(),
        )
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.showAnsweredFilter)
        assertFalse(viewModel.uiState.value.showDirectionFilter)

        viewModel.onAnsweredOnlyToggled()

        assertEquals(listOf(2L), viewModel.cardIds)
    }

    @Test
    fun `방향을 고른 채 칩과 글이 모두 사라져도 필터를 풀 수 있다`() = runTest {
        inboxRepository.listing = mixedListing()
        val viewModel = createViewModel()
        inboxRepository.listing = InboxListing(cards = emptyList(), chips = emptyList())

        viewModel.onSegmentSelected(EAST.segmentKey)

        assertTrue(viewModel.uiState.value.showDirectionFilter)
        assertTrue(viewModel.uiState.value.showAnsweredFilter)
    }

    @Test
    fun `수신함이 완전히 비면 필터를 보여주지 않는다`() = runTest {
        val state = createViewModel().uiState.value

        assertTrue(state.cards.isEmpty())
        assertFalse(state.showDirectionFilter)
        assertFalse(state.showAnsweredFilter)
    }

    @Test
    fun `화면으로 돌아오면 고른 방향의 최신 목록을 보여준다`() = runTest {
        inboxRepository.listing = mixedListing()
        val viewModel = createViewModel()
        viewModel.onSegmentSelected(EAST.segmentKey)
        inboxRepository.listing = InboxListing(
            cards = listOf(card(id = 3, status = PostRecipientStatus.OPENED, answerCount = 1)),
            chips = listOf(EAST),
        )

        viewModel.onScreenResumed()

        assertEquals(listOf(1L), viewModel.uiState.value.cards.map { it.answerCount })
        assertEquals(EAST.segmentKey, inboxRepository.requestedSegmentKeys.last())
    }

    @Test
    fun `첫 조회 중에는 화면이 보여도 다시 조회하지 않는다`() = runTest {
        inboxRepository.gate = CompletableDeferred()
        val viewModel = createViewModel()

        viewModel.onScreenResumed()

        assertEquals(1, inboxRepository.requestedSegmentKeys.size)
    }

    @Test
    fun `돌아와서 하는 조회는 로딩으로 화면을 가리지 않는다`() = runTest {
        inboxRepository.listing = mixedListing()
        val viewModel = createViewModel()
        inboxRepository.gate = CompletableDeferred()

        viewModel.onScreenResumed()

        assertEquals(2, inboxRepository.requestedSegmentKeys.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    private fun mixedListing() = InboxListing(
        cards = listOf(
            card(id = 1, status = PostRecipientStatus.AVAILABLE),
            card(id = 2, status = PostRecipientStatus.ANSWERED),
            card(id = 3, status = PostRecipientStatus.SKIP_PENDING),
        ),
        chips = listOf(EAST),
    )

    private fun card(id: Long, status: PostRecipientStatus, answerCount: Long = 0) = InboxCard(
        postRecipientId = id,
        postId = id * 10,
        status = status,
        questionText = "질문 $id",
        bodyText = null,
        media = emptyList(),
        senderCoarseRegionCode = null,
        inboundBearingDegrees = 90.0,
        distanceM = null,
        distanceBand = null,
        matchedAt = "2026-12-31T00:00:00Z",
        expiresAt = "2026-12-31T12:00:00Z",
        answerCount = answerCount,
        reactedByMe = false,
        reactionCount = 0,
        unreadAnswerCount = 0,
    )

    private companion object {
        val EAST = DirectionChip(segmentKey = "E", displayName = "동쪽", sortOrder = 1, count = 2)
    }
}

private object UnusedDirectionRepository : DirectionRepository {
    override val answersReadPostIds: Flow<Long> = emptyFlow()

    override suspend fun updatePresence(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double,
        receiveAllowed: Boolean,
    ) = unused()

    override suspend fun submitDirectionPost(
        approvedQuestionId: Long,
        schemeId: Long,
        segmentKey: String,
        bodyText: String?,
        mediaIds: List<Long>,
        idempotencyKey: String,
    ) = unused()

    override suspend fun reactToPost(postId: Long): PostReaction = unused()
    override suspend fun cancelPostReaction(postId: Long): PostReaction = unused()
    override suspend fun getAnswers(postId: Long, limit: Int): List<Answer> = unused()
    override suspend fun reactToAnswer(answerId: Long): PostReaction = unused()
    override suspend fun cancelAnswerReaction(answerId: Long): PostReaction = unused()

    override suspend fun reportPost(
        postId: Long,
        reasonCode: ReportReason,
        detail: String?,
        blockAuthor: Boolean,
    ): ReportReceipt = unused()

    override suspend fun reportAnswer(
        answerId: Long,
        reasonCode: ReportReason,
        detail: String?,
        blockAuthor: Boolean,
    ): ReportReceipt = unused()

    override suspend fun markAnswersRead(postId: Long) = unused()

    private fun unused(): Nothing = error("사용하지 않는다")
}
