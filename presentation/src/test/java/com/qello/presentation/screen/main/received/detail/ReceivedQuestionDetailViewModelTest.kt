package com.qello.presentation.screen.main.received.detail

import app.cash.turbine.test
import com.qello.domain.model.Answer
import com.qello.domain.model.InboxCard
import com.qello.domain.model.InboxDetail
import com.qello.domain.model.PostReaction
import com.qello.domain.model.PostRecipientStatus
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.InboxRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ReceivedQuestionDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** 서버에 공개된 답변. 답변 수도 서버처럼 여기서 센다. */
    private var published = emptyList<Answer>()
    private var answersError: AppError? = null
    private var answerRequests = 0

    private val inboxRepository = mockk<InboxRepository> {
        coEvery { getInboxDetail(RECIPIENT_ID) } answers { detail(answerCount = published.size.toLong()) }
        coEvery { submitAnswer(RECIPIENT_ID, any(), any(), any()) } returns MY_ANSWER_ID
    }
    private val directionRepository = mockk<DirectionRepository> {
        coEvery { getAnswers(POST_ID, any()) } answers {
            answerRequests++
            answersError?.let { throw it }
            published
        }
    }

    private fun TestScope.createViewModel() =
        ReceivedQuestionDetailViewModel(inboxRepository, directionRepository).also { viewModel ->
            viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
            viewModel.load(RECIPIENT_ID)
            viewModel.onScreenResumed()
        }

    private val ReceivedQuestionDetailViewModel.state get() = uiState.value

    @Test
    fun `접수된 답변은 검토 중으로 보여주고 답변 수에 넣지 않는다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAnswerSubmit("비가 와요")

        assertEquals(PendingAnswerUiModel(MY_ANSWER_ID, "비가 와요"), viewModel.state.pendingAnswer)
        assertEquals(0L, viewModel.state.card?.answerCount)
        assertTrue(viewModel.state.answers.isEmpty())
    }

    @Test
    fun `공개되면 검토 중 답변을 실제 답변으로 바꾸고 답변 수를 갱신한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        advanceTimeBy(5.seconds)

        published = listOf(answer(MY_ANSWER_ID))
        advanceTimeBy(5.seconds)

        assertNull(viewModel.state.pendingAnswer)
        assertEquals(listOf(MY_ANSWER_ID), viewModel.state.answers.map { it.answerId })
        assertEquals(1L, viewModel.state.card?.answerCount)
    }

    @Test
    fun `공개를 확인하면 조회를 멈춘다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        published = listOf(answer(MY_ANSWER_ID))
        advanceTimeBy(5.seconds)
        val requests = answerRequests

        advanceTimeBy(5.minutes)

        assertEquals(requests, answerRequests)
    }

    @Test
    fun `다른 사람의 답변만 공개되면 내 답변은 계속 검토 중이다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")

        published = listOf(answer(OTHER_ANSWER_ID))
        advanceTimeBy(5.seconds)

        assertNotNull(viewModel.state.pendingAnswer)
    }

    @Test
    fun `공개가 늦어지면 지연으로 바꾸고 자동 조회를 멈춘다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        advanceTimeBy(1.minutes)
        val requests = answerRequests

        assertEquals(true, viewModel.state.pendingAnswer?.isDelayed)
        advanceTimeBy(10.minutes)
        assertEquals(requests, answerRequests)
    }

    @Test
    fun `지연된 뒤 새로고침하면 공개된 답변을 반영한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        advanceTimeBy(1.minutes)
        published = listOf(answer(MY_ANSWER_ID))

        viewModel.onPendingAnswerRefresh()

        assertNull(viewModel.state.pendingAnswer)
        assertEquals(1L, viewModel.state.card?.answerCount)
    }

    @Test
    fun `새로고침해도 공개 전이면 한 번만 조회하고 지연으로 남는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        advanceTimeBy(1.minutes)
        val requests = answerRequests

        viewModel.onPendingAnswerRefresh()
        advanceTimeBy(1.minutes)

        assertEquals(requests + 1, answerRequests)
        assertEquals(true, viewModel.state.pendingAnswer?.isDelayed)
    }

    @Test
    fun `새로고침에 실패하면 오류를 알리고 다시 시도할 수 있다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        advanceTimeBy(1.minutes)

        viewModel.sideEffect.test {
            assertEquals(ReceivedQuestionDetailSideEffect.AnswerSubmitted, awaitItem())
            answersError = AppError.Network(IOException())
            viewModel.onPendingAnswerRefresh()
            assertEquals(
                ReceivedQuestionDetailSideEffect.ShowSnackbar(UiMessage.Resource(R.string.error_network)),
                awaitItem(),
            )
        }

        assertEquals(true, viewModel.state.pendingAnswer?.isDelayed)
    }

    @Test
    fun `자동 조회가 한 번 실패해도 다음 조회에서 공개를 반영한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        answersError = AppError.Network(IOException())
        advanceTimeBy(5.seconds)

        answersError = null
        published = listOf(answer(MY_ANSWER_ID))
        advanceTimeBy(5.seconds)

        assertNull(viewModel.state.pendingAnswer)
    }

    @Test
    fun `화면을 벗어나면 조회를 멈추고 돌아오면 이어서 확인한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        viewModel.onScreenPaused()
        val requests = answerRequests
        advanceTimeBy(5.minutes)
        assertEquals(requests, answerRequests)
        assertEquals(false, viewModel.state.pendingAnswer?.isDelayed)

        published = listOf(answer(MY_ANSWER_ID))
        viewModel.onScreenResumed()
        advanceTimeBy(5.seconds)

        assertNull(viewModel.state.pendingAnswer)
    }

    @Test
    fun `접수에 실패하면 검토 중 답변을 만들지 않는다`() = runTest {
        coEvery { inboxRepository.submitAnswer(any(), any(), any(), any()) } throws AppError.Network(IOException())
        val viewModel = createViewModel()

        viewModel.onAnswerSubmit("비가 와요")

        assertNull(viewModel.state.pendingAnswer)
    }

    @Test
    fun `공백만 있으면 전송하지 않는다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAnswerSubmit("   ")

        coVerify(exactly = 0) { inboxRepository.submitAnswer(any(), any(), any(), any()) }
    }

    @Test
    fun `공감 응답이 늦게 와도 갱신된 답변 수를 되돌리지 않는다`() = runTest {
        val reaction = CompletableDeferred<PostReaction>()
        coEvery { directionRepository.reactToPost(POST_ID) } coAnswers { reaction.await() }
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        viewModel.onReactionToggle()
        published = listOf(answer(MY_ANSWER_ID))
        advanceTimeBy(5.seconds)
        assertEquals(true, viewModel.state.card?.reactedByMe)

        reaction.complete(PostReaction(reacted = true, reactionCount = 1))

        assertEquals(1L, viewModel.state.card?.answerCount)
        assertEquals(1L, viewModel.state.card?.reactionCount)
        assertFalse(viewModel.state.isLoading)
    }

    private fun detail(answerCount: Long) = InboxDetail(
        card = InboxCard(
            postRecipientId = RECIPIENT_ID,
            postId = POST_ID,
            status = PostRecipientStatus.OPENED,
            questionText = "질문",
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
        ),
        openedAt = "2026-12-31T00:00:00Z",
        skipRequestedAt = null,
    )

    private fun answer(id: Long) = Answer(
        answerId = id,
        authorNickname = "켈로",
        authorCoarseRegionCode = null,
        bodyText = "비가 와요",
        media = emptyList(),
        bearingFromSenderDegrees = 90.0,
        distanceM = null,
        distanceBand = null,
        publishedAt = "2026-12-31T00:00:00Z",
        editedAt = null,
        reactedByMe = false,
        reactionCount = 0,
    )

    private companion object {
        const val RECIPIENT_ID = 1L
        const val POST_ID = 10L
        const val MY_ANSWER_ID = 100L
        const val OTHER_ANSWER_ID = 200L
    }
}
