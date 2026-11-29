package com.qello.presentation.screen.main.question.direction

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.result.AppError
import com.qello.presentation.MainDispatcherRule
import com.qello.presentation.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDirectionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val directionRepository = mockk<DirectionRepository>()
    private val viewModelStore = ViewModelStore()

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun consent_required_navigates_to_consent() = verifyFailure(
        AppError.Server(403, "DIR-APP-009", null, null, null),
        QuestionDirectionSideEffect.NavigateToLocationConsent,
    )

    @Test
    fun account_restricted_shows_snackbar() = verifyFailure(
        AppError.Server(403, "DIR-APP-007", null, null, null),
        QuestionDirectionSideEffect.ShowSnackbar(R.string.error_location_account_restricted),
    )

    @Test
    fun feature_disabled_shows_snackbar() = verifyFailure(
        AppError.Server(503, "DIR-APP-008", null, null, null),
        QuestionDirectionSideEffect.ShowSnackbar(R.string.error_location_unavailable),
    )

    @Test
    fun other_forbidden_errors_show_snackbar() = verifyFailure(
        AppError.Server(403, "OTHER", null, null, null),
        QuestionDirectionSideEffect.ShowSnackbar(R.string.error_forbidden),
    )

    @Test
    fun network_failure_shows_snackbar() = verifyFailure(
        AppError.Network(IOException()),
        QuestionDirectionSideEffect.ShowSnackbar(R.string.error_network),
    )

    private fun verifyFailure(
        error: AppError,
        expectedEffect: QuestionDirectionSideEffect,
    ) = runTest {
        val response = CompletableDeferred<Unit>()
        coEvery {
            directionRepository.submitDirectionPost(any(), any(), any(), any(), any(), any())
        } coAnswers { response.await() }
        val viewModel = QuestionDirectionViewModel(directionRepository)
        viewModelStore.put("direction", viewModel)

        viewModel.uiState.test {
            val states = this
            assertFalse(awaitItem().isSending)
            runCurrent()

            viewModel.sideEffect.test {
                viewModel.onSendClick(
                    bodyText = "question",
                    mediaId = null,
                    approvedQuestionId = 1L,
                    segmentKey = "N",
                )
                assertTrue(states.awaitItem().isSending)
                response.completeExceptionally(error)

                assertEquals(expectedEffect, awaitItem())
                assertFalse(states.awaitItem().isSending)
                coVerify(exactly = 1) {
                    directionRepository.submitDirectionPost(any(), any(), any(), any(), any(), any())
                }
                expectNoEvents()
            }
            expectNoEvents()
        }
    }
}
