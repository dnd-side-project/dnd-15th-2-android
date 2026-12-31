package com.qello.presentation.screen.splash

import app.cash.turbine.test
import com.qello.domain.model.AppBootstrap
import com.qello.domain.model.AppUpdate
import com.qello.domain.model.AppVersion
import com.qello.domain.model.Notice
import com.qello.domain.model.UserAccount
import com.qello.domain.model.Withdrawal
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val appBootstrapRepository = FakeAppBootstrapRepository()
    private val account = UserAccount(installationId = "installation", userId = "1", nickname = "켈로")
    private val userAccountRepository = mockk<UserAccountRepository> {
        every { isRegistered() } returns flowOf(true)
        every { userAccount } returns flowOf(account)
        every { clearAccount() } returns flowOf(Unit)
    }

    private fun createViewModel() = SplashViewModel(appBootstrapRepository, userAccountRepository)

    @Test
    fun `안내가 없고 가입했으면 메인으로 이동한다`() = runTest {
        createViewModel().sideEffect.test {
            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
        }
    }

    @Test
    fun `안내가 없고 가입하지 않았으면 로그인으로 이동한다`() = runTest {
        every { userAccountRepository.isRegistered() } returns flowOf(false)

        createViewModel().sideEffect.test {
            assertEquals(SplashSideEffect.NavigateToLogin, awaitItem())
        }
    }

    @Test
    fun `탈퇴 유예 중이면 메인 대신 유예 화면으로 이동한다`() = runTest {
        every { userAccountRepository.userAccount } returns flowOf(account.copy(withdrawal = Withdrawal(null)))

        createViewModel().sideEffect.test {
            assertEquals(SplashSideEffect.NavigateToWithdrawalPending, awaitItem())
        }
    }

    @Test
    fun `강제 업데이트면 업데이트 안내에서 멈추고 공지와 이동이 없다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = true), notices = listOf(notice(1)))
        val viewModel = createViewModel()

        viewModel.onUpdateLaterClick()

        assertEquals(SplashUiState.Update(update(isRequired = true)), viewModel.uiState.value)
        verify(exactly = 0) { userAccountRepository.isRegistered() }
    }

    @Test
    fun `권장 업데이트, 공지 1, 공지 2 순서로 안내한 뒤 이동한다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = false), notices = listOf(notice(1), notice(2)))
        val viewModel = createViewModel()

        viewModel.sideEffect.test {
            assertEquals(SplashUiState.Update(update(isRequired = false)), viewModel.uiState.value)
            viewModel.onUpdateLaterClick()
            assertEquals(SplashUiState.NoticePopup(notice(1)), viewModel.uiState.value)
            viewModel.onNoticeCloseClick(1)
            assertEquals(SplashUiState.NoticePopup(notice(2)), viewModel.uiState.value)
            viewModel.onNoticeCloseClick(2)

            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
            assertEquals(SplashUiState.Loading, viewModel.uiState.value)
        }
    }

    @Test
    fun `다시 보지 않기는 공지를 숨기고 닫기는 숨기지 않는다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = null, notices = listOf(notice(1), notice(2)))
        val viewModel = createViewModel()

        viewModel.onNoticeHideClick(1)
        assertEquals(SplashUiState.NoticePopup(notice(2)), viewModel.uiState.value)
        viewModel.onNoticeCloseClick(2)

        assertEquals(listOf(1L), appBootstrapRepository.hiddenNoticeIds)
    }

    @Test
    fun `같은 공지의 닫기를 두 번 눌러도 다음 공지를 건너뛰지 않는다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = null, notices = listOf(notice(1), notice(2)))
        val viewModel = createViewModel()

        viewModel.onNoticeCloseClick(1)
        viewModel.onNoticeCloseClick(1)

        assertEquals(SplashUiState.NoticePopup(notice(2)), viewModel.uiState.value)
    }

    @Test
    fun `조회에 실패하면 안내 없이 이동한다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())

        createViewModel().sideEffect.test {
            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
        }
    }

    @Test
    fun `5초 안에 응답이 없으면 안내 없이 이동한다`() = runTest {
        appBootstrapRepository.delayMillis = 6_000L
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = true), notices = emptyList())
        val viewModel = createViewModel()

        testScheduler.advanceTimeBy(4_999L)
        verify(exactly = 0) { userAccountRepository.isRegistered() }

        viewModel.sideEffect.test {
            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
        }
        assertEquals(SplashUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `가입 여부는 안내가 모두 끝난 뒤에 확인한다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = null, notices = listOf(notice(1)))
        val viewModel = createViewModel()

        verify(exactly = 0) { userAccountRepository.isRegistered() }

        viewModel.onNoticeCloseClick(1)

        verify(exactly = 1) { userAccountRepository.isRegistered() }
    }

    private fun update(isRequired: Boolean) = AppUpdate(
        currentVersion = AppVersion(1, 0, 0),
        latestVersion = AppVersion(1, 2, 0),
        storeUrl = "https://store.test/qello",
        isRequired = isRequired,
    )

    private fun notice(id: Long) = Notice(id = id, title = "공지 $id", body = "본문 $id", linkUrl = null)
}
