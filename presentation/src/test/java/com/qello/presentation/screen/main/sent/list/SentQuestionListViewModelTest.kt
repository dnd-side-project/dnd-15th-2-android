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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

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

    private fun TestScope.createViewModel() =
        SentQuestionListViewModel(sentPostRepository, directionRepository).also { viewModel ->
            viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
            viewModel.loadMore()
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

    private fun detail(card: SentPostCard) = SentPostDetail(card = card, answersReadAt = null)

    private fun card(id: Long, answers: Long, unread: Long) = SentPostCard(
        postId = id,
        questionText = "질문 $id",
        bodyText = null,
        media = emptyList(),
        coarseRegionCode = null,
        submittedAt = "2026-12-31T00:00:00Z",
        expiresAt = "2026-12-31T12:00:00Z",
        answerCount = answers,
        reactionCount = 0,
        unreadAnswerCount = unread,
    )

    private companion object {
        val CURSOR = SentPostCursor(submittedAt = "2026-12-31T00:00:00Z", postId = 2)
    }
}
