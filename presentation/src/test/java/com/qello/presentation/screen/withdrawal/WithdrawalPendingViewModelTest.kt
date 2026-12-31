package com.qello.presentation.screen.withdrawal

import app.cash.turbine.test
import com.qello.domain.model.UserAccount
import com.qello.domain.model.Withdrawal
import com.qello.domain.repository.ProfileRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class WithdrawalPendingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val account = MutableStateFlow(
        UserAccount(installationId = "installation", userId = "1", nickname = "켈로", withdrawal = Withdrawal(DELETION_AT)),
    )
    private val userAccountRepository = mockk<UserAccountRepository> {
        every { userAccount } returns account
        every { clearAccount() } returns flowOf(Unit)
        every { cancelWithdrawal() } returns flowOf(Unit)
    }
    private val profileRepository = mockk<ProfileRepository> {
        every { refreshProfileIfStale() } returns flowOf(Unit)
    }

    private fun createViewModel() = WithdrawalPendingViewModel(userAccountRepository, profileRepository)

    private fun failWith(error: AppError): Flow<Unit> = flow { throw error }

    private fun serverError(status: Int, code: String) =
        AppError.Server(status = status, code = code, field = null, reason = null, message = "처리할 수 없어요")

    @Test
    fun `서버가 정한 삭제 예정 시각을 보여준다`() = runTest {
        assertEquals(WithdrawalPendingUiState(scheduledDeletionAt = DELETION_AT), createViewModel().uiState.value)
    }

    @Test
    fun `삭제가 끝난 계정이면 열자마자 기한이 지났다고 안내한다`() = runTest {
        every { profileRepository.refreshProfileIfStale() } returns failWith(serverError(401, "AUT-APP-002"))

        assertTrue(createViewModel().uiState.value.isExpired)
    }

    @Test
    fun `상태를 확인하지 못하면 철회할 수 있게 둔다`() = runTest {
        every { profileRepository.refreshProfileIfStale() } returns failWith(AppError.Network(IOException()))

        assertFalse(createViewModel().uiState.value.isExpired)
    }

    @Test
    fun `기한이 지나 철회가 거절되면 기한 경과로 바꾼다`() = runTest {
        every { userAccountRepository.cancelWithdrawal() } returns failWith(serverError(409, "ACC-DOM-004"))
        val viewModel = createViewModel()

        viewModel.onCancelWithdrawalClick()

        assertTrue(viewModel.uiState.value.isExpired)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `통신 문제로 철회하지 못하면 이유를 알리고 다시 시도할 수 있다`() = runTest {
        every { userAccountRepository.cancelWithdrawal() } returns failWith(AppError.Network(IOException()))
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            viewModel.onCancelWithdrawalClick()
            assertEquals(
                WithdrawalPendingSideEffect.ShowSnackbar(UiMessage.Resource(R.string.error_network)),
                awaitItem(),
            )
        }

        assertEquals(WithdrawalPendingUiState(scheduledDeletionAt = DELETION_AT), viewModel.uiState.value)
    }

    @Test
    fun `기한 경과를 확인하면 계정 정보를 지우고 로그인으로 이동한다`() = runTest {
        every { userAccountRepository.cancelWithdrawal() } returns failWith(serverError(409, "ACC-DOM-004"))
        val viewModel = createViewModel()
        viewModel.onCancelWithdrawalClick()

        viewModel.sideEffect.test {
            viewModel.onExpiredConfirmClick()
            assertEquals(WithdrawalPendingSideEffect.NavigateToLogin, awaitItem())
        }

        verify(exactly = 1) { userAccountRepository.clearAccount() }
    }

    @Test
    fun `기한이 지나지 않았으면 계정 정보를 지우지 않는다`() = runTest {
        createViewModel().onExpiredConfirmClick()

        verify(exactly = 0) { userAccountRepository.clearAccount() }
    }

    /** 유예 화면의 ViewModel은 화면을 떠나도 남아 있어 다음 탈퇴 때 다시 쓰인다. */
    @Test
    fun `철회한 뒤 다시 탈퇴해도 철회할 수 있다`() = runTest {
        val viewModel = createViewModel()

        repeat(2) { viewModel.onCancelWithdrawalClick() }

        verify(exactly = 2) { userAccountRepository.cancelWithdrawal() }
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `새로 가입한 계정이 탈퇴하면 이전 계정의 기한 경과를 보여주지 않는다`() = runTest {
        every { userAccountRepository.cancelWithdrawal() } returns failWith(serverError(409, "ACC-DOM-004"))
        val viewModel = createViewModel()
        viewModel.onCancelWithdrawalClick()

        viewModel.onExpiredConfirmClick()

        assertFalse(viewModel.uiState.value.isExpired)
    }

    private companion object {
        const val DELETION_AT = "2027-01-30T00:00:00Z"
    }
}
