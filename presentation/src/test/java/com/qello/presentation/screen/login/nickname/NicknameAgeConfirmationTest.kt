package com.qello.presentation.screen.login.nickname

import androidx.lifecycle.SavedStateHandle
import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.TermsType
import com.qello.domain.repository.TermsRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.presentation.model.AgreementItem
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class NicknameAgeConfirmationTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userAccountRepository = mockk<UserAccountRepository>(relaxUnitFun = true)
    private val termsRepository = mockk<TermsRepository> {
        every { getAgreements() } returns flowOf(AGREEMENTS)
    }

    private fun createViewModel() = NicknameViewModel(
        savedStateHandle = SavedStateHandle(),
        userAccountRepository = userAccountRepository,
        mediaRepository = mockk(),
        profileRepository = mockk(),
        termsRepository = termsRepository,
    ).apply {
        onNicknameChanged("켈로")
        onSignUpClick()
    }

    @Test
    fun `만 14세 이상을 체크하지 않으면 가입 요청을 보내지 않는다`() = runTest {
        val viewModel = createViewModel()
        (AgreementItem.entries - AgreementItem.AGE_OVER_14).forEach(viewModel::onAgreementToggle)

        viewModel.onAgreeAndSignUpClick()

        coVerify(exactly = 0) { userAccountRepository.createAccount(any(), any(), any()) }
    }

    @Test
    fun `모두 체크하면 만 14세 이상 확인 값을 true로 보낸다`() = runTest {
        val viewModel = createViewModel()
        AgreementItem.entries.forEach(viewModel::onAgreementToggle)

        viewModel.onAgreeAndSignUpClick()

        coVerify(exactly = 1) { userAccountRepository.createAccount("켈로", AGREEMENTS, true) }
    }

    private companion object {
        val AGREEMENTS = TermsType.entries.map { TermsAgreement(it, "v1") }
    }
}
