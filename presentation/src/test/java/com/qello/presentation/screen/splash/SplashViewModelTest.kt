package com.qello.presentation.screen.splash

import app.cash.turbine.test
import com.qello.domain.model.AppBootstrap
import com.qello.domain.model.AppUpdate
import com.qello.domain.model.AppVersion
import com.qello.domain.model.Notice
import com.qello.domain.model.UserAccount
import com.qello.domain.model.Withdrawal
import com.qello.domain.network.NetworkMonitor
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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

    private val isOnline = MutableStateFlow(true)
    private val networkMonitor = object : NetworkMonitor {
        override val isOnline = this@SplashViewModelTest.isOnline
    }

    private fun createViewModel() = SplashViewModel(appBootstrapRepository, userAccountRepository, networkMonitor)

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
    fun `조회에 실패하면 들어가지 않고 다시 시도하게 한다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())

        val viewModel = createViewModel()

        assertEquals(SplashUiState.LoadFailed, viewModel.uiState.value)
        verify(exactly = 0) { userAccountRepository.isRegistered() }
    }

    @Test
    fun `5초 안에 응답이 없으면 들어가지 않고 다시 시도하게 한다`() = runTest {
        appBootstrapRepository.delayMillis = 6_000L
        val viewModel = createViewModel()

        testScheduler.advanceTimeBy(4_999L)
        assertEquals(SplashUiState.Loading, viewModel.uiState.value)
        testScheduler.advanceTimeBy(2L)

        assertEquals(SplashUiState.LoadFailed, viewModel.uiState.value)
        verify(exactly = 0) { userAccountRepository.isRegistered() }
    }

    @Test
    fun `조회에 실패해도 저장된 정책이 필수 업데이트면 업데이트 안내로 막는다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())
        appBootstrapRepository.savedRequiredUpdate = update(isRequired = true)

        val viewModel = createViewModel()
        viewModel.onUpdateLaterClick()

        assertEquals(SplashUiState.Update(update(isRequired = true)), viewModel.uiState.value)
        verify(exactly = 0) { userAccountRepository.isRegistered() }
    }

    @Test
    fun `다시 시도해 성공하면 안내를 거쳐 이동한다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())
        val viewModel = createViewModel()
        appBootstrapRepository.error = null
        appBootstrapRepository.bootstrap = AppBootstrap(update = null, notices = listOf(notice(1)))

        viewModel.sideEffect.test {
            viewModel.onRetryClick()
            assertEquals(SplashUiState.NoticePopup(notice(1)), viewModel.uiState.value)
            viewModel.onNoticeCloseClick(1)

            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
        }
    }

    @Test
    fun `다시 시도를 연달아 눌러도 한 번만 조회한다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())
        val viewModel = createViewModel()
        appBootstrapRepository.delayMillis = 1_000L

        viewModel.onRetryClick()
        viewModel.onRetryClick()

        assertEquals(SplashUiState.Loading, viewModel.uiState.value)
        assertEquals(2, appBootstrapRepository.bootstrapRequestCount)
    }

    @Test
    fun `연결이 복구되면 다시 조회하고 지원하는 버전만 들어간다`() = runTest {
        isOnline.value = false
        appBootstrapRepository.error = AppError.Network(IOException())
        val viewModel = createViewModel()
        appBootstrapRepository.error = null

        viewModel.sideEffect.test {
            isOnline.value = true

            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
        }
    }

    @Test
    fun `저장된 정책으로 막은 뒤 연결이 복구되고 정책이 완화됐으면 들어간다`() = runTest {
        isOnline.value = false
        appBootstrapRepository.error = AppError.Network(IOException())
        appBootstrapRepository.savedRequiredUpdate = update(isRequired = true)
        val viewModel = createViewModel()
        appBootstrapRepository.error = null

        viewModel.sideEffect.test {
            isOnline.value = true

            assertEquals(SplashSideEffect.NavigateToMain, awaitItem())
        }
    }

    @Test
    fun `연결이 복구돼도 여전히 필수 업데이트면 계속 막는다`() = runTest {
        isOnline.value = false
        appBootstrapRepository.error = AppError.Network(IOException())
        val viewModel = createViewModel()
        appBootstrapRepository.error = null
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = true), notices = emptyList())

        isOnline.value = true

        assertEquals(SplashUiState.Update(update(isRequired = true)), viewModel.uiState.value)
        verify(exactly = 0) { userAccountRepository.isRegistered() }
    }

    @Test
    fun `조회하는 중에 연결이 복구됐는데 그 조회가 실패하면 한 번 더 조회한다`() = runTest {
        isOnline.value = false
        appBootstrapRepository.delayMillis = 1_000L
        appBootstrapRepository.error = AppError.Network(IOException())
        createViewModel()

        isOnline.value = true
        testScheduler.advanceTimeBy(10_000L)

        assertEquals(2, appBootstrapRepository.bootstrapRequestCount)
    }

    @Test
    fun `확인을 마친 뒤에는 연결이 바뀌어도 다시 조회하지 않는다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = null, notices = listOf(notice(1)))
        val viewModel = createViewModel()

        isOnline.value = false
        isOnline.value = true

        assertEquals(1, appBootstrapRepository.bootstrapRequestCount)
        assertEquals(SplashUiState.NoticePopup(notice(1)), viewModel.uiState.value)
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
