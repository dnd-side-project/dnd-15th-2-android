package com.qello.presentation.screen.main.question.direction

import app.cash.turbine.test
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class QuestionDirectionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val directionRepository = mockk<DirectionRepository> {
        coEvery { submitDirectionPost(any(), any(), any(), any(), any(), any()) } returns Unit
    }

    // MainDispatcherRule이 적용된 뒤에 만들어야 viewModelScope가 테스트 디스패처에서 돈다
    private val viewModel by lazy { createViewModel() }

    private val submissionKeys = QuestionSubmissionKeys()

    @Test
    fun `글과 사진이 모두 없으면 보내지 않고 안내한다`() = runTest {
        viewModel.sideEffect.test {
            send(bodyText = "  ", mediaId = null)
            assertEquals(
                QuestionDirectionSideEffect.ShowSnackbar(UiMessage.Resource(R.string.direction_send_content_required)),
                awaitItem(),
            )
        }

        verifySent(times = 0)
    }

    @Test
    fun `글만 보낼 수 있다`() = runTest {
        send(bodyText = "본문", mediaId = null)

        coVerify(exactly = 1) { directionRepository.submitDirectionPost(QUESTION_ID, any(), SEGMENT, "본문", emptyList(), any()) }
    }

    @Test
    fun `사진만 보낼 수 있다`() = runTest {
        send(bodyText = "", mediaId = 7L)

        coVerify(exactly = 1) { directionRepository.submitDirectionPost(QUESTION_ID, any(), SEGMENT, null, listOf(7L), any()) }
    }

    @Test
    fun `보내는 중에 다시 눌러도 한 번만 보낸다`() = runTest {
        val response = CompletableDeferred<Unit>()
        coEvery { directionRepository.submitDirectionPost(any(), any(), any(), any(), any(), any()) } coAnswers { response.await() }

        send(bodyText = "본문", mediaId = 7L)
        send(bodyText = "본문", mediaId = 7L)
        response.complete(Unit)

        verifySent(times = 1)
    }

    @Test
    fun `전송에 실패한 뒤 같은 내용을 다시 보내면 같은 키를 쓴다`() = runTest {
        val keys = recordKeys(failures = 2)

        repeat(3) { send(bodyText = "본문", mediaId = 7L) }

        assertEquals(3, keys.size)
        assertEquals(1, keys.distinct().size)
    }

    @Test
    fun `전송에 실패한 뒤 화면을 나갔다 와서 같은 내용을 보내도 같은 키를 쓴다`() = runTest {
        val keys = recordKeys(failures = 1)

        send(bodyText = "본문", mediaId = 7L)
        send(bodyText = "본문", mediaId = 7L, viewModel = createViewModel())

        assertEquals(2, keys.size)
        assertEquals(keys[0], keys[1])
    }

    @Test
    fun `질문 방향 글 사진 중 하나라도 바뀌면 새 키를 쓴다`() = runTest {
        val keys = recordKeys(failures = 5)

        send(bodyText = "본문", mediaId = 7L)
        send(bodyText = "다른 본문", mediaId = 7L)
        send(bodyText = "본문", mediaId = 8L)
        send(bodyText = "본문", mediaId = 7L, segmentKey = "E")
        send(bodyText = "본문", mediaId = 7L, approvedQuestionId = 11L)

        assertEquals(5, keys.distinct().size)
    }

    @Test
    fun `다른 방향으로 보냈다가 처음 방향으로 다시 보내면 처음 키를 쓴다`() = runTest {
        val keys = recordKeys(failures = 2)

        send(bodyText = "본문", mediaId = null)
        send(bodyText = "본문", mediaId = null, segmentKey = "E")
        send(bodyText = "본문", mediaId = null)

        assertEquals(keys[0], keys[2])
        assertNotEquals(keys[0], keys[1])
    }

    @Test
    fun `전송에 성공한 뒤 같은 내용을 보내면 새 키를 쓴다`() = runTest {
        val keys = recordKeys(failures = 1)

        send(bodyText = "본문", mediaId = null)
        send(bodyText = "본문", mediaId = null)
        send(bodyText = "본문", mediaId = null, viewModel = createViewModel())

        assertEquals(keys[0], keys[1])
        assertNotEquals(keys[1], keys[2])
    }

    private fun createViewModel() = QuestionDirectionViewModel(directionRepository, submissionKeys)

    /** 처음 [failures]번은 응답을 받지 못하고, 그 뒤로는 성공한다. 보낸 키를 순서대로 담는다. */
    private fun recordKeys(failures: Int): List<String> {
        val keys = mutableListOf<String>()
        coEvery { directionRepository.submitDirectionPost(any(), any(), any(), any(), any(), any()) } coAnswers {
            keys += arg<String>(5)
            if (keys.size <= failures) throw AppError.Network(IOException("timeout"))
        }
        return keys
    }

    private fun send(
        bodyText: String,
        mediaId: Long?,
        segmentKey: String = SEGMENT,
        approvedQuestionId: Long = QUESTION_ID,
        viewModel: QuestionDirectionViewModel = this.viewModel,
    ) = viewModel.onSendClick(
        bodyText = bodyText,
        mediaId = mediaId,
        approvedQuestionId = approvedQuestionId,
        segmentKey = segmentKey,
    )

    private fun verifySent(times: Int) =
        coVerify(exactly = times) { directionRepository.submitDirectionPost(any(), any(), any(), any(), any(), any()) }

    private companion object {
        const val QUESTION_ID = 10L
        const val SEGMENT = "N"
    }
}
