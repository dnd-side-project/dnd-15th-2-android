package com.qello.presentation.screen.login.nickname

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.TermsType
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.presentation.model.AgreementItem
import com.qello.presentation.screen.terms.FakeTermsRepository
import com.qello.presentation.screen.terms.TermsUiState
import com.qello.presentation.screen.terms.termsOf
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NicknameViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val termsRepository = FakeTermsRepository()
    private val userAccountRepository = mockk<UserAccountRepository> {
        every { createAccount(any(), any(), any()) } returns flowOf(Unit)
    }

    private fun TestScope.createViewModel(): NicknameViewModel = NicknameViewModel(
        savedStateHandle = SavedStateHandle(),
        userAccountRepository = userAccountRepository,
        mediaRepository = mockk(),
        profileRepository = mockk(),
        termsRepository = termsRepository,
    ).also { viewModel ->
        viewModel.uiState.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        viewModel.onNicknameChanged(NICKNAME)
    }

    @Test
    fun `화면에 보여준 약관 버전으로 가입한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onSignUpClick()
        termsRepository.terms = termsOf("v2")
        viewModel.onAgreementToggleAll()

        viewModel.sideEffect.test {
            viewModel.onAgreeAndSignUpClick()
            assertEquals(NicknameSideEffect.NavigateToWelcome(NICKNAME), awaitItem())
        }

        verify(exactly = 1) { userAccountRepository.createAccount(NICKNAME, agreementsOf("v1"), true) }
    }

    @Test
    fun `약관 조회에 실패하면 가입할 수 없고 다시 시도하면 가입할 수 있다`() = runTest {
        termsRepository.error = AppError.Network(IOException())
        val viewModel = createViewModel()
        viewModel.onSignUpClick()
        viewModel.onAgreementToggleAll()

        viewModel.onAgreeAndSignUpClick()

        assertEquals(TermsUiState.Error, viewModel.uiState.value.terms)
        verify(exactly = 0) { userAccountRepository.createAccount(any(), any(), any()) }

        termsRepository.error = null
        viewModel.onTermsRetryClick()
        viewModel.onAgreementToggleAll()
        viewModel.onAgreeAndSignUpClick()

        verify(exactly = 1) { userAccountRepository.createAccount(NICKNAME, agreementsOf("v1"), true) }
    }

    @Test
    fun `시행 중이 아닌 약관이 있으면 가입할 수 없다`() = runTest {
        termsRepository.terms = termsOf("v1").drop(1)
        val viewModel = createViewModel()

        viewModel.onSignUpClick()

        assertEquals(TermsUiState.Error, viewModel.uiState.value.terms)
    }

    @Test
    fun `가입 중 약관이 바뀌면 체크를 풀고 새 약관으로 다시 동의받는다`() = runTest {
        every { userAccountRepository.createAccount(NICKNAME, agreementsOf("v1"), true) } returns flow {
            throw AppError.Server(status = 400, code = "AUT-APP-014", field = null, reason = null, message = null)
        }
        val viewModel = createViewModel()
        viewModel.onSignUpClick()
        viewModel.onAgreementToggleAll()
        termsRepository.terms = termsOf("v2")

        viewModel.onAgreeAndSignUpClick()

        with(viewModel.uiState.value) {
            assertTrue(isTermsSheetVisible)
            assertTrue(isTermsUpdated)
            assertFalse(isSubmitting)
            assertEquals(emptySet<AgreementItem>(), agreedItems)
            assertEquals(TermsUiState.Success(termsOf("v2")), terms)
        }

        viewModel.onAgreementToggleAll()
        viewModel.onAgreeAndSignUpClick()

        verify(exactly = 1) { userAccountRepository.createAccount(NICKNAME, agreementsOf("v2"), true) }
        assertFalse(viewModel.uiState.value.isTermsUpdated)
    }

    @Test
    fun `시트를 다시 열면 약관이 그대로일 때만 체크를 남긴다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onSignUpClick()
        viewModel.onAgreementToggle(AgreementItem.SERVICE)
        viewModel.onTermsSheetDismiss()

        viewModel.onSignUpClick()
        assertEquals(setOf(AgreementItem.SERVICE), viewModel.uiState.value.agreedItems)

        viewModel.onTermsSheetDismiss()
        termsRepository.terms = termsOf("v2")
        viewModel.onSignUpClick()
        assertEquals(emptySet<AgreementItem>(), viewModel.uiState.value.agreedItems)
    }

    private fun agreementsOf(version: String) = TermsType.entries.map { TermsAgreement(it, version) }

    private companion object {
        const val NICKNAME = "켈로"
    }
}
