package com.qello.presentation.screen.main.question.direction

import app.cash.turbine.test
import com.qello.domain.repository.DirectionRepository
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QuestionDirectionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val directionRepository = mockk<DirectionRepository> {
        coEvery { submitDirectionPost(any(), any(), any(), any(), any(), any()) } returns Unit
    }

    // MainDispatcherRule이 적용된 뒤에 만들어야 viewModelScope가 테스트 디스패처에서 돈다
    private val viewModel by lazy { QuestionDirectionViewModel(directionRepository) }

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

    private fun send(bodyText: String, mediaId: Long?) = viewModel.onSendClick(
        bodyText = bodyText,
        mediaId = mediaId,
        approvedQuestionId = QUESTION_ID,
        segmentKey = SEGMENT,
    )

    private fun verifySent(times: Int) =
        coVerify(exactly = times) { directionRepository.submitDirectionPost(any(), any(), any(), any(), any(), any()) }

    private companion object {
        const val QUESTION_ID = 10L
        const val SEGMENT = "N"
    }
}
