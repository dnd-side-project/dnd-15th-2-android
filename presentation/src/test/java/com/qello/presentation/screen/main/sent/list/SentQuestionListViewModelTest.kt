package com.qello.presentation.screen.main.sent.list

import app.cash.turbine.test
import com.qello.domain.model.SentPostCard
import com.qello.domain.model.SentPostCursor
import com.qello.domain.model.SentPostDetail
import com.qello.domain.model.SentPostPage
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.SentPostRepository
import com.qello.domain.result.AppError
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SentQuestionListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val answersRead = MutableSharedFlow<Long>()
    private val directionRepository = mockk<DirectionRepository> {
        every { answersReadPostIds } returns answersRead
    }
    private val sentPostRepository = mockk<SentPostRepository> {
        coEvery { getSentPosts(any(), null, any()) } returns SentPostPage(
            cards = listOf(card(id = 1, answers = 2, unread = 1), card(id = 2, answers = 3, unread = 3)),
            nextCursor = CURSOR,
        )
        coEvery { getSentPosts(any(), CURSOR, any()) } returns SentPostPage(
            cards = listOf(card(id = 3, answers = 1, unread = 1)),
            nextCursor = null,
        )
    }

    private fun TestScope.createViewModel() = openFirstPage().also { it.loadMore() }

    private fun TestScope.openFirstPage() =
        SentQuestionListViewModel(sentPostRepository, directionRepository).also { viewModel ->
            viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        }

    /** postId, 전체 답변 수, 미읽음 수 */
    private val SentQuestionListViewModel.counts
        get() = uiState.value.cards.map { Triple(it.postId, it.answerCount, it.unreadAnswerCount) }

    @Test
    fun `답변을 읽으면 그 질문의 배지만 없애고 전체 답변 수와 다른 카드는 유지한다`() = runTest {
        coEvery { sentPostRepository.getSentPostDetail(1) } returns detail(card(id = 1, answers = 2, unread = 0))
        val viewModel = createViewModel()

        answersRead.emit(1)

        assertEquals(listOf(Triple(1L, 2L, 0L), Triple(2L, 3L, 3L), Triple(3L, 1L, 1L)), viewModel.counts)
    }

    @Test
    fun `읽은 뒤 도착한 답변은 새 답변으로 보여준다`() = runTest {
        coEvery { sentPostRepository.getSentPostDetail(1) } returns detail(card(id = 1, answers = 3, unread = 1))
        val viewModel = createViewModel()

        answersRead.emit(1)

        assertEquals(Triple(1L, 3L, 1L), viewModel.counts.first())
    }

    @Test
    fun `읽음 처리 뒤 카드 조회에 실패하면 알리지 않고 읽은 배지만 없앤다`() = runTest {
        coEvery { sentPostRepository.getSentPostDetail(1) } throws AppError.Network(IOException())
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            answersRead.emit(1)

            expectNoEvents()
        }
        assertEquals(Triple(1L, 2L, 0L), viewModel.counts.first())
    }

    @Test
    fun `목록에 없는 질문은 조회하지 않는다`() = runTest {
        val viewModel = createViewModel()

        answersRead.emit(99)

        coVerify(exactly = 0) { sentPostRepository.getSentPostDetail(any()) }
        assertEquals(listOf(1L, 2L, 3L), viewModel.counts.map { it.first })
    }

    @Test
    fun `목록으로 돌아오면 불러온 모든 카드의 답변 수를 갱신한다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        val viewModel = createViewModel(server)
        assertEquals(25, viewModel.counts.size)
        server.answer(2)
        server.answer(23)

        viewModel.onScreenResumed()

        assertEquals((1L..25L).toList(), viewModel.counts.map { it.first })
        assertEquals(listOf(Triple(2L, 1L, 1L), Triple(23L, 1L, 1L)), viewModel.counts.filter { it.third > 0 })
    }

    @Test
    fun `돌아왔을 때 새로 보낸 질문을 맨 위에 한 번만 보여준다`() = runTest {
        val server = FakeServer(postIds = 1L..60L)
        val viewModel = createViewModel(server)
        viewModel.loadMore()
        assertEquals(60, viewModel.counts.size)
        server.postIds = listOf(100L) + server.postIds

        viewModel.onScreenResumed()

        assertEquals(listOf(100L) + (1L..60L), viewModel.counts.map { it.first })
    }

    @Test
    fun `갱신한 뒤에도 다음 페이지를 이어서 불러온다`() = runTest {
        val server = FakeServer(postIds = 1L..50L)
        val viewModel = createViewModel(server)
        server.postIds = listOf(100L) + server.postIds

        viewModel.onScreenResumed()
        viewModel.loadMore()

        assertEquals(listOf(100L) + (1L..50L), viewModel.counts.map { it.first })
    }

    @Test
    fun `갱신에 실패하면 알리지 않고 기존 목록을 유지한다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        val viewModel = createViewModel(server)
        server.error = AppError.Network(IOException())

        viewModel.sideEffect.test {
            viewModel.onScreenResumed()

            expectNoEvents()
        }
        assertEquals(1, server.failedRequests)
        assertEquals(25, viewModel.counts.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `갱신 중에는 로딩 화면으로 목록을 가리지 않는다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        val viewModel = createViewModel(server)
        val gate = CompletableDeferred<Unit>()
        server.gate = gate
        server.answer(1)

        viewModel.onScreenResumed()
        assertFalse(viewModel.uiState.value.isLoading)
        gate.complete(Unit)

        assertEquals(Triple(1L, 1L, 1L), viewModel.counts.first())
    }

    @Test
    fun `갱신 중에 읽음 처리가 끝나면 예전 응답으로 배지를 되살리지 않는다`() = runTest {
        val server = FakeServer(postIds = 1L..20L)
        server.answer(1)
        val viewModel = createViewModel(server)
        val gate = CompletableDeferred<Unit>()
        server.gate = gate

        viewModel.onScreenResumed()
        server.read(1)
        val reading = launch { answersRead.emit(1) }
        runCurrent()
        gate.complete(Unit)
        reading.join()
        runCurrent()

        assertEquals(Triple(1L, 1L, 0L), viewModel.counts.first())
    }

    @Test
    fun `갱신 중에 요청한 다음 페이지는 갱신이 끝난 뒤 불러온다`() = runTest {
        val server = FakeServer(postIds = 1L..60L)
        val viewModel = createViewModel(server)
        assertEquals(40, viewModel.counts.size)
        val gate = CompletableDeferred<Unit>()
        server.gate = gate
        server.answer(1)

        viewModel.onScreenResumed()
        viewModel.loadMore()
        gate.complete(Unit)

        assertEquals((1L..60L).toList(), viewModel.counts.map { it.first })
        assertEquals(Triple(1L, 1L, 1L), viewModel.counts.first())
    }

    @Test
    fun `첫 페이지에 답변 온 질문이 없으면 다음 페이지에서 찾아 보여준다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        (21L..25L).forEach(server::answer)
        val viewModel = openFirstPage(server)

        viewModel.onAnsweredOnlyToggled()
        assertEquals((21L..25L).toList(), viewModel.ids)

        viewModel.onAnsweredOnlyToggled()
        assertEquals((1L..25L).toList(), viewModel.ids)
    }

    @Test
    fun `답변 온 질문이 나올 때까지 빈 페이지를 여러 번 넘긴다`() = runTest {
        val server = FakeServer(postIds = 1L..300L)
        server.answer(290)
        val viewModel = openFirstPage(server)

        viewModel.onAnsweredOnlyToggled()

        assertEquals(listOf(290L), viewModel.ids)
        assertFalse(viewModel.uiState.value.isLoadingMore)
    }

    @Test
    fun `일부만 찾은 뒤 다음 페이지가 비어도 이어서 찾는다`() = runTest {
        val server = FakeServer(postIds = 1L..300L)
        server.answer(1)
        server.answer(290)
        val viewModel = openFirstPage(server)
        viewModel.onAnsweredOnlyToggled()
        assertEquals(listOf(1L), viewModel.ids)

        viewModel.loadMore()

        assertEquals(listOf(1L, 290L), viewModel.ids)
    }

    @Test
    fun `끝까지 답변 온 질문이 없으면 빈 상태로 끝내고 더 요청하지 않는다`() = runTest {
        val server = FakeServer(postIds = 1L..60L)
        val viewModel = openFirstPage(server)
        assertFalse(viewModel.uiState.value.isEndReached)

        viewModel.onAnsweredOnlyToggled()
        assertTrue(viewModel.ids.isEmpty())
        assertTrue(viewModel.uiState.value.isEndReached)

        val requests = server.requests
        viewModel.loadMore()
        assertEquals(requests, server.requests)
    }

    @Test
    fun `찾는 중에 실패하면 자동 요청을 멈추고 다시 시도하면 이어서 찾는다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        server.answer(25)
        val viewModel = openFirstPage(server)
        server.error = AppError.Network(IOException())

        viewModel.onAnsweredOnlyToggled()
        viewModel.loadMore()
        assertEquals(1, server.failedRequests)
        assertTrue(viewModel.uiState.value.isLoadFailed)
        assertFalse(viewModel.uiState.value.isEndReached)

        server.error = null
        viewModel.onRetryClick()
        assertEquals(listOf(25L), viewModel.ids)
        assertFalse(viewModel.uiState.value.isLoadFailed)
    }

    @Test
    fun `찾는 중에 실패했어도 화면으로 돌아오면 이어서 찾는다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        server.answer(25)
        val viewModel = openFirstPage(server)
        server.error = AppError.Network(IOException())
        viewModel.onAnsweredOnlyToggled()
        server.error = null

        viewModel.onScreenResumed()

        assertEquals(listOf(25L), viewModel.ids)
        assertFalse(viewModel.uiState.value.isLoadFailed)
    }

    @Test
    fun `찾는 중에 필터를 끄면 더 찾지 않는다`() = runTest {
        val server = FakeServer(postIds = 1L..300L)
        val viewModel = openFirstPage(server)
        val gate = CompletableDeferred<Unit>()
        server.gate = gate
        viewModel.onAnsweredOnlyToggled()
        val requests = server.requests

        viewModel.onAnsweredOnlyToggled()
        gate.complete(Unit)

        assertEquals(requests, server.requests)
        assertFalse(viewModel.uiState.value.isLoadingMore)
    }

    @Test
    fun `첫 조회가 끝나기 전에 필터를 켜도 다음 페이지에서 찾는다`() = runTest {
        val server = FakeServer(postIds = 1L..25L)
        server.answer(25)
        val gate = CompletableDeferred<Unit>()
        server.gate = gate
        val viewModel = openFirstPage(server)

        viewModel.onAnsweredOnlyToggled()
        gate.complete(Unit)

        assertEquals(listOf(25L), viewModel.ids)
    }

    @Test
    fun `첫 조회에 실패하면 빈 상태로 끝내지 않고 다시 시도할 수 있다`() = runTest {
        val server = FakeServer(postIds = 1L..5L)
        server.error = AppError.Network(IOException())
        val viewModel = openFirstPage(server)
        assertTrue(viewModel.uiState.value.isLoadFailed)
        assertFalse(viewModel.uiState.value.isEndReached)

        server.error = null
        viewModel.onRetryClick()

        assertEquals((1L..5L).toList(), viewModel.ids)
        assertFalse(viewModel.uiState.value.isLoadFailed)
    }

    private val SentQuestionListViewModel.ids get() = uiState.value.cards.map { it.postId }

    private fun TestScope.createViewModel(server: FakeServer) = openFirstPage(server).also { it.loadMore() }

    private fun TestScope.openFirstPage(server: FakeServer): SentQuestionListViewModel {
        coEvery { sentPostRepository.getSentPosts(any(), any(), any()) } coAnswers { server.page(secondArg(), thirdArg()) }
        coEvery { sentPostRepository.getSentPostDetail(any()) } coAnswers { detail(server.card(firstArg())) }
        return openFirstPage()
    }

    /** 앞에 있는 질문일수록 최근에 보낸 것이다. 실제 서버처럼 요청한 순간의 값을 응답한다. */
    private inner class FakeServer(postIds: Iterable<Long>) {
        var postIds = postIds.toList()
        var error: AppError? = null
        var gate: CompletableDeferred<Unit>? = null
        var requests = 0
        var failedRequests = 0
        private val answers = mutableMapOf<Long, Long>()
        private val unread = mutableMapOf<Long, Long>()

        fun answer(postId: Long) {
            answers.merge(postId, 1, Long::plus)
            unread.merge(postId, 1, Long::plus)
        }

        fun read(postId: Long) {
            unread.remove(postId)
        }

        fun card(postId: Long) = card(
            id = postId,
            answers = answers[postId] ?: 0,
            unread = unread[postId] ?: 0,
            // 새로 보낸 질문(100번)이 가장 최근이고, 나머지는 번호가 클수록 오래됐다.
            submittedAt = Instant.parse("2026-12-31T00:00:00Z").minusSeconds(if (postId == 100L) 0 else postId).toString(),
        )

        suspend fun page(cursor: SentPostCursor?, limit: Int): SentPostPage {
            requests++
            error?.let {
                failedRequests++
                throw it
            }
            val start = cursor?.let { postIds.indexOf(it.postId) + 1 } ?: 0
            val page = postIds.drop(start).take(limit).map { card(it) }
            gate?.await()
            return SentPostPage(
                cards = page,
                nextCursor = page.lastOrNull()?.takeIf { page.size == limit }?.let { SentPostCursor(it.submittedAt, it.postId) },
            )
        }
    }

    private fun detail(card: SentPostCard) = SentPostDetail(card = card, answersReadAt = null)

    private fun card(
        id: Long,
        answers: Long,
        unread: Long,
        submittedAt: String = "2026-12-31T00:00:00Z",
    ) = SentPostCard(
        postId = id,
        questionText = "질문 $id",
        bodyText = null,
        media = emptyList(),
        coarseRegionCode = null,
        submittedAt = submittedAt,
        expiresAt = "2026-12-31T12:00:00Z",
        answerCount = answers,
        reactionCount = 0,
        unreadAnswerCount = unread,
    )

    private companion object {
        val CURSOR = SentPostCursor(submittedAt = "2026-12-31T00:00:00Z", postId = 2)
    }
}
