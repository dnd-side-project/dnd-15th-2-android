package com.qello.presentation.screen.main.setting.withdrawal

import app.cash.turbine.test
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class WithdrawalViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val requests = mutableListOf<CompletableDeferred<Unit>>()
    private val userAccountRepository = mockk<UserAccountRepository> {
        every { requestWithdrawal() } returns flow {
            emit(CompletableDeferred<Unit>().also { requests += it }.await())
        }
    }
    private val viewModel = WithdrawalViewModel(userAccountRepository)

    @Test
    fun `안내를 확인하지 않으면 탈퇴를 요청하지 않는다`() = runTest {
        viewModel.onWithdrawConfirm()

        assertTrue(requests.isEmpty())
        assertFalse(viewModel.uiState.value.canWithdraw)
    }

    @Test
    fun `요청 중에 여러 번 눌러도 한 번만 요청한다`() = runTest {
        viewModel.onNoticeConfirmedChange(true)

        repeat(3) { viewModel.onWithdrawConfirm() }

        assertEquals(1, requests.size)
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `요청에 실패하면 이유를 알리고 다시 시도할 수 있다`() = runTest {
        viewModel.onNoticeConfirmedChange(true)
        viewModel.onWithdrawConfirm()

        viewModel.sideEffect.test {
            requests.single().completeExceptionally(AppError.Network(IOException()))
            assertEquals(
                WithdrawalSideEffect.ShowSnackbar(UiMessage.Resource(R.string.error_network)),
                awaitItem(),
            )
        }

        assertTrue(viewModel.uiState.value.canWithdraw)
    }
}
