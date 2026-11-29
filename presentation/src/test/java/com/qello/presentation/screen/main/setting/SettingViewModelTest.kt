package com.qello.presentation.screen.main.setting

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.qello.domain.model.LocationConsent
import com.qello.domain.model.UserProfile
import com.qello.domain.repository.LocationConsentRepository
import com.qello.domain.repository.ProfileRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profileRepository = mockk<ProfileRepository>()
    private val locationConsentRepository = mockk<LocationConsentRepository>()
    private val consentFlow = MutableStateFlow<LocationConsent?>(LocationConsent(true, "dev-v1"))
    private val profileFlow = MutableStateFlow(
        UserProfile(
            userId = 1L,
            nickname = "nickname",
            profileImageUrl = "https://example.test/profile.png",
            profileImageExpiresAt = "2026-12-01T00:00:00Z",
            usesDefaultProfileImage = false,
        ),
    )
    private val viewModelStore = ViewModelStore()

    @Before
    fun setUp() {
        every { profileRepository.profile } returns profileFlow
        every { locationConsentRepository.consent } returns consentFlow
        coEvery { profileRepository.refreshProfileIfStale() } returns Unit
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun row_visible_only_when_consented() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            assertTrue(viewModel.uiState.value.isLocationConsented)

            consentFlow.value = LocationConsent(false, "dev-v1")
            runCurrent()
            assertFalse(viewModel.uiState.value.isLocationConsented)
            consentFlow.value = null
            runCurrent()
            assertFalse(viewModel.uiState.value.isLocationConsented)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun confirm_withdraws_once_and_shows_success() = runTest {
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<LocationConsent>()
        coEvery { locationConsentRepository.withdraw() } coAnswers {
            started.complete(Unit)
            response.await().also { consentFlow.value = it }
        }
        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            viewModel.onWithdrawClick()
            runCurrent()
            assertTrue(viewModel.uiState.value.showWithdrawDialog)

            viewModel.sideEffect.test {
                viewModel.onWithdrawConfirm()
                started.await()
                runCurrent()
                assertTrue(viewModel.uiState.value.isWithdrawing)
                viewModel.onWithdrawConfirm()
                runCurrent()
                coVerify(exactly = 1) { locationConsentRepository.withdraw() }

                response.complete(LocationConsent(false, "dev-v1"))
                assertEquals(SettingSideEffect.ShowSnackbar(R.string.setting_withdraw_success), awaitItem())
                runCurrent()
                assertFalse(viewModel.uiState.value.showWithdrawDialog)
                assertFalse(viewModel.uiState.value.isWithdrawing)
                assertFalse(viewModel.uiState.value.isLocationConsented)
                coVerify(exactly = 1) { locationConsentRepository.withdraw() }
                expectNoEvents()
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun withdraw_failure_shows_error() = runTest {
        coEvery { locationConsentRepository.withdraw() } throws AppError.Network(IOException())
        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            viewModel.onWithdrawClick()

            viewModel.sideEffect.test {
                viewModel.onWithdrawConfirm()

                assertEquals(SettingSideEffect.ShowSnackbar(R.string.error_network), awaitItem())
                runCurrent()
                assertFalse(viewModel.uiState.value.isWithdrawing)
                assertTrue(viewModel.uiState.value.showWithdrawDialog)
                assertTrue(viewModel.uiState.value.isLocationConsented)
                expectNoEvents()
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dismiss_closes_dialog_without_withdrawing() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            viewModel.onWithdrawClick()
            runCurrent()
            assertTrue(viewModel.uiState.value.showWithdrawDialog)

            viewModel.onWithdrawDismiss()
            runCurrent()

            assertFalse(viewModel.uiState.value.showWithdrawDialog)
            coVerify(exactly = 0) { locationConsentRepository.withdraw() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun cached_consent_skips_refresh() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            assertTrue(viewModel.uiState.value.isLocationConsented)
            coVerify(exactly = 0) { locationConsentRepository.refresh() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun uncached_consent_is_refreshed() = runTest {
        consentFlow.value = null
        coEvery { locationConsentRepository.refresh() } coAnswers {
            LocationConsent(true, "dev-v1").also { consentFlow.value = it }
        }

        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            assertTrue(viewModel.uiState.value.isLocationConsented)
            coVerify(exactly = 1) { locationConsentRepository.refresh() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun consent_refresh_failure_keeps_row_hidden_without_snackbar() = runTest {
        consentFlow.value = null
        coEvery { locationConsentRepository.refresh() } throws
            AppError.Server(503, "DIR-APP-008", null, null, null)

        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            assertFalse(viewModel.uiState.value.isLocationConsented)
            viewModel.sideEffect.test { expectNoEvents() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun profile_loading_and_updates_are_preserved() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            runCurrent()
            assertEquals("nickname", viewModel.uiState.value.nickname)
            assertEquals("https://example.test/profile.png", viewModel.uiState.value.profileImageUrl)

            profileFlow.value = profileFlow.value.copy(
                nickname = "updated",
                profileImageUrl = "https://example.test/updated.png",
            )
            runCurrent()

            assertEquals("updated", viewModel.uiState.value.nickname)
            assertEquals("https://example.test/updated.png", viewModel.uiState.value.profileImageUrl)
            coVerify(exactly = 1) { profileRepository.refreshProfileIfStale() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun profile_loading_failure_still_shows_snackbar() = runTest {
        coEvery { profileRepository.refreshProfileIfStale() } throws AppError.Network(IOException())

        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            assertEquals(SettingSideEffect.ShowSnackbar(R.string.error_network), awaitItem())
            expectNoEvents()
        }
    }

    private fun createViewModel(): SettingViewModel =
        SettingViewModel(profileRepository, locationConsentRepository).also {
            viewModelStore.put("setting", it)
        }
}
