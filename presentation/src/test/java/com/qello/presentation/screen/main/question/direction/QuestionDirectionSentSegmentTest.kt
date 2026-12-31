package com.qello.presentation.screen.main.question.direction

import app.cash.turbine.test
import com.qello.domain.repository.DirectionRepository
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QuestionDirectionSentSegmentTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `전송에 성공하면 서버에 보낸 방향을 완료 화면으로 넘긴다`() = runTest {
        val sentSegments = mutableListOf<String>()
        val repository = mockk<DirectionRepository> {
            coEvery { submitDirectionPost(any(), any(), capture(sentSegments), any(), any(), any()) } returns Unit
        }
        val viewModel = QuestionDirectionViewModel(repository, QuestionSubmissionKeys())

        viewModel.sideEffect.test {
            viewModel.onSendClick(bodyText = "본문", mediaId = null, approvedQuestionId = 10L, segmentKey = "NW")

            assertEquals(QuestionDirectionSideEffect.NavigateToComplete(segmentKey = "NW"), awaitItem())
        }
        assertEquals(listOf("NW"), sentSegments)
    }
}
