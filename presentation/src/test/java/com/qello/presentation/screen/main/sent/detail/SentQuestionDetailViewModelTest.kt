package com.qello.presentation.screen.main.sent.detail

import com.qello.domain.model.SentPostCard
import com.qello.domain.model.SentPostDetail
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.SentPostRepository
import com.qello.domain.result.AppError
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SentQuestionDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val sentPostRepository = mockk<SentPostRepository> {
        coEvery { getSentPostDetail(POST_ID) } returns SentPostDetail(card = card(), answersReadAt = null)
    }
    private val directionRepository = mockk<DirectionRepository> {
        coEvery { markAnswersRead(POST_ID) } returns Unit
    }

    @Test
    fun `답변을 불러온 뒤에 읽음 처리한다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { directionRepository.getAnswers(POST_ID, any()) } coAnswers {
            gate.await()
            emptyList()
        }
        SentQuestionDetailViewModel(sentPostRepository, directionRepository).load(POST_ID)
        coVerify(exactly = 0) { directionRepository.markAnswersRead(any()) }

        gate.complete(Unit)

        coVerify(exactly = 1) { directionRepository.markAnswersRead(POST_ID) }
    }

    @Test
    fun `답변을 불러오지 못하면 읽음 처리하지 않는다`() = runTest {
        coEvery { directionRepository.getAnswers(POST_ID, any()) } throws AppError.Network(IOException())

        SentQuestionDetailViewModel(sentPostRepository, directionRepository).load(POST_ID)

        coVerify(exactly = 0) { directionRepository.markAnswersRead(any()) }
    }

    private fun card() = SentPostCard(
        postId = POST_ID,
        questionText = "질문",
        bodyText = null,
        media = emptyList(),
        coarseRegionCode = null,
        submittedAt = "2026-12-31T00:00:00Z",
        expiresAt = "2026-12-31T12:00:00Z",
        answerCount = 1,
        reactionCount = 0,
        unreadAnswerCount = 1,
    )

    private companion object {
        const val POST_ID = 1L
    }
}
