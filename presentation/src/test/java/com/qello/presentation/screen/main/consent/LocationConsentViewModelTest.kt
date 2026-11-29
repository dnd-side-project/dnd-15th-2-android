package com.qello.presentation.screen.main.consent

import app.cash.turbine.test
import com.qello.domain.model.LocationConsent
import com.qello.domain.repository.LocationConsentRepository
import com.qello.domain.result.AppError
import com.qello.presentation.MainDispatcherRule
import com.qello.presentation.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class LocationConsentViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<LocationConsentRepository>()

    @Test
    fun loads_current_terms_version() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(false, "dev-v1")

        val viewModel = LocationConsentViewModel(repository)

        assertEquals("dev-v1", viewModel.uiState.value.termsVersion)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.canAgree)
    }

    @Test
    fun agree_disabled_when_terms_not_published() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(false, null)
        val viewModel = LocationConsentViewModel(repository)

        viewModel.onAgreeClick()

        assertFalse(viewModel.uiState.value.canAgree)
        coVerify(exactly = 0) { repository.agree(any()) }
    }

    @Test
    fun agree_success_closes() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(false, "dev-v1")
        coEvery { repository.agree("dev-v1") } returns LocationConsent(true, "dev-v1")
        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            viewModel.onAgreeClick()

            assertEquals(LocationConsentSideEffect.Close, awaitItem())
            assertFalse(viewModel.uiState.value.isSubmitting)
            expectNoEvents()
        }
    }

    @Test
    fun double_tap_sends_once() = runTest {
        val agreeStarted = CompletableDeferred<Unit>()
        val response = CompletableDeferred<LocationConsent>()
        coEvery { repository.refresh() } returns LocationConsent(false, "dev-v1")
        coEvery { repository.agree("dev-v1") } coAnswers {
            agreeStarted.complete(Unit)
            response.await()
        }
        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            viewModel.onAgreeClick()
            agreeStarted.await()
            assertTrue(viewModel.uiState.value.isSubmitting)
            assertFalse(viewModel.uiState.value.canAgree)
            viewModel.onAgreeClick()

            coVerify(exactly = 1) { repository.agree("dev-v1") }
            response.complete(LocationConsent(true, "dev-v1"))
            assertEquals(LocationConsentSideEffect.Close, awaitItem())
            assertFalse(viewModel.uiState.value.isSubmitting)
            expectNoEvents()
        }
    }

    @Test
    fun terms_outdated_refreshes_and_stays() = runTest {
        coEvery { repository.refresh() } returnsMany listOf(
            LocationConsent(false, "dev-v1"),
            LocationConsent(false, "dev-v2"),
        )
        coEvery { repository.agree("dev-v1") } throws
            AppError.Server(409, "DIR-APP-010", null, null, null)
        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            viewModel.onAgreeClick()

            assertEquals(
                LocationConsentSideEffect.ShowSnackbar(R.string.error_location_terms_outdated),
                awaitItem(),
            )
            val state = viewModel.uiState.first { it.termsVersion == "dev-v2" && !it.isSubmitting }
            assertTrue(state.canAgree)
            coVerify(exactly = 2) { repository.refresh() }
            expectNoEvents()
        }
    }

    @Test
    fun already_consented_closes_immediately() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(true, "dev-v1")

        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            assertEquals(LocationConsentSideEffect.Close, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun refresh_failure_shows_snackbar_and_disables_agree() = runTest {
        coEvery { repository.refresh() } throws AppError.Network(IOException())

        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            assertEquals(LocationConsentSideEffect.ShowSnackbar(R.string.error_network), awaitItem())
            assertFalse(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.canAgree)
            expectNoEvents()
        }
    }

    @Test
    fun feature_disabled_shows_snackbar_and_closes() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(false, "dev-v1")
        coEvery { repository.agree("dev-v1") } throws
            AppError.Server(503, "DIR-APP-008", null, null, null)
        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            viewModel.onAgreeClick()

            assertEquals(LocationConsentSideEffect.ShowSnackbar(R.string.error_location_unavailable), awaitItem())
            assertEquals(LocationConsentSideEffect.Close, awaitItem())
            assertFalse(viewModel.uiState.value.isSubmitting)
            expectNoEvents()
        }
    }

    @Test
    fun account_restricted_shows_snackbar_and_closes() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(false, "dev-v1")
        coEvery { repository.agree("dev-v1") } throws
            AppError.Server(403, "DIR-APP-007", null, null, null)
        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            viewModel.onAgreeClick()

            assertEquals(LocationConsentSideEffect.ShowSnackbar(R.string.error_location_account_restricted), awaitItem())
            assertEquals(LocationConsentSideEffect.Close, awaitItem())
            assertFalse(viewModel.uiState.value.isSubmitting)
            expectNoEvents()
        }
    }

    @Test
    fun agree_network_failure_shows_snackbar_and_stays() = runTest {
        coEvery { repository.refresh() } returns LocationConsent(false, "dev-v1")
        coEvery { repository.agree("dev-v1") } throws AppError.Network(IOException())
        val viewModel = LocationConsentViewModel(repository)

        viewModel.sideEffect.test {
            viewModel.onAgreeClick()

            assertEquals(LocationConsentSideEffect.ShowSnackbar(R.string.error_network), awaitItem())
            assertTrue(viewModel.uiState.value.canAgree)
            expectNoEvents()
        }
    }
}
