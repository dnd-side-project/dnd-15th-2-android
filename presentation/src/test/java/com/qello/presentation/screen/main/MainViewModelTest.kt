package com.qello.presentation.screen.main

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.qello.domain.model.LocationConsent
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.LocationConsentRepository
import com.qello.domain.result.AppError
import com.qello.presentation.MainDispatcherRule
import com.qello.presentation.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val directionRepository = mockk<DirectionRepository>()
    private val locationConsentRepository = mockk<LocationConsentRepository>()
    private val consentFlow = MutableStateFlow<LocationConsent?>(null)
    private val viewModelStore = ViewModelStore()

    @Before
    fun setUp() {
        every { locationConsentRepository.consent } returns consentFlow
        coEvery { directionRepository.updatePresence(any(), any(), any(), any()) } returns Unit
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun navigates_to_consent_when_not_consented() = runTest {
        refreshReturns(consented = false)

        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            assertEquals(MainSideEffect.NavigateToLocationConsent, awaitItem())
            coVerify(exactly = 1) { locationConsentRepository.refresh() }
            expectNoEvents()
        }
    }

    @Test
    fun navigates_to_consent_only_once() = runTest {
        refreshReturns(consented = false)
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            assertEquals(MainSideEffect.NavigateToLocationConsent, awaitItem())
            runCurrent()
            consentFlow.value = LocationConsent(true, "dev-v1")
            runCurrent()
            consentFlow.value = LocationConsent(false, "dev-v2")
            runCurrent()

            coVerify(exactly = 1) { locationConsentRepository.refresh() }
            expectNoEvents()
        }
    }

    @Test
    fun refresh_failure_does_not_navigate() = runTest {
        coEvery { locationConsentRepository.refresh() } throws
            AppError.Server(503, "DIR-APP-008", null, null, null)

        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            assertEquals(MainSideEffect.ShowSnackbar(R.string.error_location_unavailable), awaitItem())
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun network_refresh_failure_does_not_navigate() = runTest {
        coEvery { locationConsentRepository.refresh() } throws AppError.Network(IOException())

        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            assertEquals(MainSideEffect.ShowSnackbar(R.string.error_network), awaitItem())
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun no_presence_without_consent() = runTest {
        refreshReturns(consented = false)
        val viewModel = createViewModel()

        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()

        coVerify(exactly = 0) { directionRepository.updatePresence(any(), any(), any(), any()) }
    }

    @Test
    fun presence_sent_once_when_consented() = runTest {
        refreshReturns(consented = true)
        val viewModel = createViewModel()

        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()
        viewModel.onLocationObtained(38.0, 128.0, 20.0)
        runCurrent()

        coVerify(exactly = 1) { directionRepository.updatePresence(37.0, 127.0, 10.0, true) }
        coVerify(exactly = 1) { directionRepository.updatePresence(any(), any(), any(), any()) }
    }

    @Test
    fun presence_sent_after_consent_granted_later() = runTest {
        refreshReturns(consented = false)
        val viewModel = createViewModel()
        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()
        coVerify(exactly = 0) { directionRepository.updatePresence(any(), any(), any(), any()) }

        consentFlow.value = LocationConsent(true, "dev-v1")
        runCurrent()

        coVerify(exactly = 1) { directionRepository.updatePresence(37.0, 127.0, 10.0, true) }
    }

    @Test
    fun presence_resent_after_reconsent() = runTest {
        refreshReturns(consented = true)
        val viewModel = createViewModel()
        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()
        coVerify(exactly = 1) { directionRepository.updatePresence(any(), any(), any(), any()) }

        consentFlow.value = LocationConsent(false, "dev-v1")
        runCurrent()
        consentFlow.value = LocationConsent(true, "dev-v1")
        runCurrent()

        coVerify(exactly = 2) { directionRepository.updatePresence(37.0, 127.0, 10.0, true) }
    }

    @Test
    fun null_consent_does_not_reset_presence_sent() = runTest {
        refreshReturns(consented = true)
        val viewModel = createViewModel()
        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()

        consentFlow.value = null
        runCurrent()
        consentFlow.value = LocationConsent(true, "dev-v1")
        runCurrent()

        coVerify(exactly = 1) { directionRepository.updatePresence(any(), any(), any(), any()) }
    }

    @Test
    fun update_in_flight_does_not_duplicate_presence() = runTest {
        refreshReturns(consented = true)
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<Unit>()
        coEvery { directionRepository.updatePresence(any(), any(), any(), any()) } coAnswers {
            started.complete(Unit)
            response.await()
        }
        val viewModel = createViewModel()
        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()
        started.await()

        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        viewModel.onLocationObtained(38.0, 128.0, 20.0)
        runCurrent()
        coVerify(exactly = 1) { directionRepository.updatePresence(any(), any(), any(), any()) }
        response.complete(Unit)
        runCurrent()

        coVerify(exactly = 1) { directionRepository.updatePresence(any(), any(), any(), any()) }
    }

    @Test
    fun presence_resent_after_reconsent_while_update_in_flight() = runTest {
        refreshReturns(consented = true)
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<Unit>()
        coEvery { directionRepository.updatePresence(any(), any(), any(), any()) } coAnswers {
            started.complete(Unit)
            response.await()
        }
        val viewModel = createViewModel()
        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()
        started.await()

        consentFlow.value = LocationConsent(false, "dev-v1")
        runCurrent()
        consentFlow.value = LocationConsent(true, "dev-v1")
        runCurrent()
        response.complete(Unit)
        runCurrent()

        coVerify(exactly = 2) { directionRepository.updatePresence(37.0, 127.0, 10.0, true) }
    }

    @Test
    fun withdraw_during_inflight_presence_then_reconsent_resends() = runTest {
        refreshReturns(consented = true)
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<Unit>()
        val consentAtCalls = mutableListOf<Boolean?>()
        coEvery { directionRepository.updatePresence(any(), any(), any(), any()) } coAnswers {
            consentAtCalls += consentFlow.value?.consented
            started.complete(Unit)
            response.await()
        }
        val viewModel = createViewModel()
        viewModel.onLocationObtained(37.0, 127.0, 10.0)
        runCurrent()
        started.await()

        viewModel.onLocationObtained(38.0, 128.0, 20.0)
        runCurrent()
        viewModel.onLocationObtained(39.0, 129.0, 30.0)
        runCurrent()
        consentFlow.value = LocationConsent(false, "dev-v1")
        runCurrent()
        response.complete(Unit)
        runCurrent()

        assertEquals(listOf(true), consentAtCalls)

        consentFlow.value = LocationConsent(true, "dev-v1")
        runCurrent()

        coVerify(exactly = 2) { directionRepository.updatePresence(any(), any(), any(), any()) }
        coVerify(exactly = 1) { directionRepository.updatePresence(39.0, 129.0, 30.0, true) }
        assertEquals(listOf(true, true), consentAtCalls)
    }

    private fun refreshReturns(consented: Boolean) {
        val result = LocationConsent(consented, "dev-v1")
        coEvery { locationConsentRepository.refresh() } coAnswers {
            consentFlow.value = result
            result
        }
    }

    private fun createViewModel(): MainViewModel =
        MainViewModel(directionRepository, locationConsentRepository).also {
            viewModelStore.put("main", it)
        }
}
