package com.qello.presentation.screen.main.received.detail

import app.cash.turbine.test
import com.qello.domain.model.Answer
import com.qello.domain.model.InboxCard
import com.qello.domain.model.InboxDetail
import com.qello.domain.model.MediaAsset
import com.qello.domain.model.PostReaction
import com.qello.domain.model.PostRecipientStatus
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.InboxRepository
import com.qello.domain.repository.MediaRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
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
    private var status = PostRecipientStatus.OPENED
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

    private val mediaRepository = mockk<MediaRepository>()

    private fun TestScope.createViewModel() =
        ReceivedQuestionDetailViewModel(inboxRepository, directionRepository, mediaRepository).also { viewModel ->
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

    /** 테스트가 원하는 시점에 접수 결과를 정하고, 요청마다 보낸 멱등 키를 모은다. */
    private fun stubSubmit(keys: MutableList<String> = mutableListOf()): MutableList<CompletableDeferred<Long>> {
        val requests = mutableListOf<CompletableDeferred<Long>>()
        coEvery { inboxRepository.submitAnswer(RECIPIENT_ID, any(), any(), capture(keys)) } coAnswers {
            CompletableDeferred<Long>().also { requests += it }.await()
        }
        return requests
    }

    private fun networkError() = AppError.Network(IOException())

    @Test
    fun `전송 중에 여러 번 눌러도 한 번만 요청한다`() = runTest {
        val requests = stubSubmit()
        val viewModel = createViewModel()

        repeat(3) { viewModel.onAnswerSubmit("비가 와요") }

        assertEquals(1, requests.size)
        assertTrue(viewModel.state.isSubmittingAnswer)
        assertFalse(viewModel.state.canWriteAnswer)
    }

    @Test
    fun `검토 중에는 다시 전송하지 않는다`() = runTest {
        val requests = stubSubmit()
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        requests.single().complete(MY_ANSWER_ID)

        viewModel.onAnswerSubmit("또 와요")

        assertEquals(1, requests.size)
        assertFalse(viewModel.state.isSubmittingAnswer)
        assertFalse(viewModel.state.canWriteAnswer)
    }

    @Test
    fun `이미 답변한 질문에는 전송하지 않는다`() = runTest {
        val requests = stubSubmit()
        status = PostRecipientStatus.ANSWERED
        val viewModel = createViewModel()

        viewModel.onAnswerSubmit("비가 와요")

        assertTrue(requests.isEmpty())
        assertTrue(viewModel.state.isAnswered)
        assertFalse(viewModel.state.canWriteAnswer)
    }

    @Test
    fun `상세를 불러오기 전에는 답변을 쓸 수 없다`() = runTest {
        assertFalse(ReceivedQuestionDetailUiState(isLoading = true).canWriteAnswer)
    }

    @Test
    fun `공개가 늦어지면 다시 답변할 수 있다`() = runTest {
        val requests = stubSubmit()
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        requests.single().complete(MY_ANSWER_ID)
        advanceTimeBy(1.minutes)
        assertTrue(viewModel.state.canWriteAnswer)

        viewModel.onAnswerSubmit("다시 써요")
        requests.last().complete(OTHER_ANSWER_ID)

        assertEquals(PendingAnswerUiModel(OTHER_ANSWER_ID, "다시 써요"), viewModel.state.pendingAnswer)
    }

    @Test
    fun `전송에 실패하면 잠금을 풀고 같은 글은 같은 키로 재시도한다`() = runTest {
        val keys = mutableListOf<String>()
        val requests = stubSubmit(keys)
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        requests.single().completeExceptionally(networkError())
        assertFalse(viewModel.state.isSubmittingAnswer)
        assertTrue(viewModel.state.canWriteAnswer)

        viewModel.onAnswerSubmit("비가 와요 ")

        assertEquals(2, keys.size)
        assertEquals(1, keys.toSet().size)
    }

    @Test
    fun `글을 바꿔 재시도하면 새 키를 쓴다`() = runTest {
        val keys = mutableListOf<String>()
        val requests = stubSubmit(keys)
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        requests.single().completeExceptionally(networkError())

        viewModel.onAnswerSubmit("눈이 와요")

        assertEquals(2, keys.toSet().size)
    }

    @Test
    fun `접수된 뒤에는 같은 글이라도 새 키를 쓴다`() = runTest {
        val keys = mutableListOf<String>()
        val requests = stubSubmit(keys)
        val viewModel = createViewModel()
        viewModel.onAnswerSubmit("비가 와요")
        requests.single().complete(MY_ANSWER_ID)
        advanceTimeBy(1.minutes)

        viewModel.onAnswerSubmit("비가 와요")

        assertEquals(2, keys.toSet().size)
    }

    @Test
    fun `300자까지만 전송한다`() = runTest {
        val requests = stubSubmit()
        val viewModel = createViewModel()

        viewModel.onAnswerSubmit("가".repeat(301))
        assertTrue(requests.isEmpty())

        viewModel.onAnswerSubmit(" " + "😀".repeat(300) + " ")
        assertEquals(1, requests.size)
    }

    private fun stubUpload(uri: String): CompletableDeferred<MediaAsset> {
        val upload = CompletableDeferred<MediaAsset>()
        every { mediaRepository.uploadImage(uri) } returns flow { emit(upload.await()) }
        return upload
    }

    private fun ready(mediaId: Long) = MediaAsset(mediaId = mediaId, isReady = true)

    private fun ReceivedQuestionDetailViewModel.attachPhoto(mediaId: Long, uri: String = PHOTO) {
        stubUpload(uri).complete(ready(mediaId))
        onAnswerPhotoPicked(uri)
    }

    @Test
    fun `사진 업로드 중에는 전송하지 않고 끝나면 사진과 함께 전송한다`() = runTest {
        val upload = stubUpload(PHOTO)
        val viewModel = createViewModel()

        viewModel.onAnswerPhotoPicked(PHOTO)
        viewModel.onAnswerSubmit("비가 와요")
        assertEquals(AnswerPhotoUiModel(PHOTO), viewModel.state.answerPhoto)
        coVerify(exactly = 0) { inboxRepository.submitAnswer(any(), any(), any(), any()) }

        upload.complete(ready(7L))
        viewModel.onAnswerSubmit("비가 와요")
        coVerify(exactly = 1) { inboxRepository.submitAnswer(RECIPIENT_ID, "비가 와요", listOf(7L), any()) }
    }

    @Test
    fun `접수되면 검토 중 답변에 사진을 보여주고 입력창의 사진은 비운다`() = runTest {
        val viewModel = createViewModel()
        viewModel.attachPhoto(mediaId = 7L)

        viewModel.onAnswerSubmit("비가 와요")

        assertEquals(PendingAnswerUiModel(MY_ANSWER_ID, "비가 와요", PHOTO), viewModel.state.pendingAnswer)
        assertNull(viewModel.state.answerPhoto)
    }

    @Test
    fun `사진만으로는 전송하지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.attachPhoto(mediaId = 7L)

        viewModel.onAnswerSubmit(" ")

        assertEquals(AnswerPhotoUiModel(PHOTO, 7L), viewModel.state.answerPhoto)
        coVerify(exactly = 0) { inboxRepository.submitAnswer(any(), any(), any(), any()) }
    }

    @Test
    fun `업로드에 실패하면 사진을 지우고 이유를 안내한다`() = runTest {
        val upload = stubUpload(PHOTO)
        val viewModel = createViewModel()
        viewModel.onAnswerPhotoPicked(PHOTO)

        viewModel.sideEffect.test {
            upload.completeExceptionally(networkError())
            assertEquals(snackbar(R.string.error_network), awaitItem())
        }
        assertNull(viewModel.state.answerPhoto)
    }

    @Test
    fun `거절된 사진은 지우고 이유를 안내한다`() = runTest {
        val upload = stubUpload(PHOTO)
        val viewModel = createViewModel()
        viewModel.onAnswerPhotoPicked(PHOTO)

        viewModel.sideEffect.test {
            upload.complete(MediaAsset(mediaId = 7L, isReady = false))
            assertEquals(snackbar(R.string.question_compose_photo_rejected), awaitItem())
        }
        assertNull(viewModel.state.answerPhoto)
    }

    @Test
    fun `사진을 바꾸거나 지우면 이전 업로드 결과를 무시한다`() = runTest {
        val previous = stubUpload(PHOTO)
        val latest = stubUpload(OTHER_PHOTO)
        val viewModel = createViewModel()
        viewModel.onAnswerPhotoPicked(PHOTO)
        viewModel.onAnswerPhotoPicked(OTHER_PHOTO)

        previous.complete(ready(7L))
        assertEquals(AnswerPhotoUiModel(OTHER_PHOTO), viewModel.state.answerPhoto)

        viewModel.onAnswerPhotoRemoved()
        latest.complete(ready(8L))
        assertNull(viewModel.state.answerPhoto)
    }

    @Test
    fun `전송에 실패하면 사진을 남기고 그대로 재시도할 때만 같은 키를 쓴다`() = runTest {
        val keys = mutableListOf<String>()
        val requests = stubSubmit(keys)
        val viewModel = createViewModel()
        viewModel.attachPhoto(mediaId = 7L)
        viewModel.onAnswerSubmit("비가 와요")
        requests.last().completeExceptionally(networkError())
        assertEquals(AnswerPhotoUiModel(PHOTO, 7L), viewModel.state.answerPhoto)

        viewModel.onAnswerSubmit("비가 와요")
        requests.last().completeExceptionally(networkError())
        assertEquals(1, keys.toSet().size)

        viewModel.attachPhoto(mediaId = 8L, uri = OTHER_PHOTO)
        viewModel.onAnswerSubmit("비가 와요")
        assertEquals(3, keys.size)
        assertEquals(2, keys.toSet().size)
    }

    @Test
    fun `전송 중에는 사진을 바꾸거나 지울 수 없다`() = runTest {
        stubSubmit()
        stubUpload(OTHER_PHOTO)
        val viewModel = createViewModel()
        viewModel.attachPhoto(mediaId = 7L)
        viewModel.onAnswerSubmit("비가 와요")

        viewModel.onAnswerPhotoPicked(OTHER_PHOTO)
        viewModel.onAnswerPhotoRemoved()

        assertEquals(AnswerPhotoUiModel(PHOTO, 7L), viewModel.state.answerPhoto)
    }

    private fun snackbar(messageRes: Int) =
        ReceivedQuestionDetailSideEffect.ShowSnackbar(UiMessage.Resource(messageRes))

    private fun detail(answerCount: Long) = InboxDetail(
        card = InboxCard(
            postRecipientId = RECIPIENT_ID,
            postId = POST_ID,
            status = status,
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
        const val PHOTO = "content://photo/1"
        const val OTHER_PHOTO = "content://photo/2"
    }
}
