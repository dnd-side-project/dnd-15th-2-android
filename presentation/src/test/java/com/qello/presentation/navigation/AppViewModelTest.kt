package com.qello.presentation.navigation

import com.qello.domain.model.AppBootstrap
import com.qello.domain.model.AppUpdate
import com.qello.domain.model.AppVersion
import com.qello.domain.model.UserAccount
import com.qello.domain.network.AppVersionMonitor
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import com.qello.presentation.screen.splash.FakeAppBootstrapRepository
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class AppViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val appBootstrapRepository = FakeAppBootstrapRepository()
    private val userAccountRepository = mockk<UserAccountRepository> {
        every { userAccount } returns flowOf(
            UserAccount(installationId = "installation", userId = "1", nickname = "켈로"),
        )
    }
    private val versionRejected = MutableSharedFlow<Unit>()
    private val appVersionMonitor = object : AppVersionMonitor {
        override val versionRejected = this@AppViewModelTest.versionRejected
    }

    private fun createViewModel() = AppViewModel(userAccountRepository, appBootstrapRepository, appVersionMonitor)

    private fun update(isRequired: Boolean, latest: AppVersion = AppVersion(1, 0, 1)) = AppUpdate(
        currentVersion = AppVersion(1, 0, 0),
        latestVersion = latest,
        storeUrl = "https://store.test",
        isRequired = isRequired,
    )

    @Test
    fun `거절되기 전에는 정책을 조회하거나 안내하지 않는다`() = runTest {
        val viewModel = createViewModel()

        assertNull(viewModel.requiredUpdate.value)
        assertEquals(0, appBootstrapRepository.bootstrapRequestCount)
    }

    @Test
    fun `거절되면 저장된 정책 대신 새로 조회한 필수 업데이트를 안내한다`() = runTest {
        appBootstrapRepository.savedRequiredUpdate = update(isRequired = true)
        val latest = update(isRequired = true, latest = AppVersion(1, 2, 0))
        appBootstrapRepository.bootstrap = AppBootstrap(update = latest, notices = emptyList())
        val viewModel = createViewModel()

        versionRejected.emit(Unit)

        assertEquals(latest, viewModel.requiredUpdate.value)
    }

    @Test
    fun `이미 안내하고 있으면 다시 거절돼도 조회하지 않는다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = true), notices = emptyList())
        createViewModel()

        repeat(3) { versionRejected.emit(Unit) }

        assertEquals(1, appBootstrapRepository.bootstrapRequestCount)
    }

    @Test
    fun `조회하지 못하면 저장된 필수 업데이트를 안내한다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())
        appBootstrapRepository.savedRequiredUpdate = update(isRequired = true)
        val viewModel = createViewModel()

        versionRejected.emit(Unit)

        assertEquals(update(isRequired = true), viewModel.requiredUpdate.value)
    }

    @Test
    fun `조회하지 못하고 저장된 안내도 없으면 다음 거절 때 다시 조회한다`() = runTest {
        appBootstrapRepository.error = AppError.Network(IOException())
        val viewModel = createViewModel()
        versionRejected.emit(Unit)
        assertNull(viewModel.requiredUpdate.value)

        appBootstrapRepository.error = null
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = true), notices = emptyList())
        versionRejected.emit(Unit)

        assertEquals(update(isRequired = true), viewModel.requiredUpdate.value)
    }

    @Test
    fun `다시 조회한 정책이 권장 업데이트면 사용을 막지 않는다`() = runTest {
        appBootstrapRepository.bootstrap = AppBootstrap(update = update(isRequired = false), notices = emptyList())
        val viewModel = createViewModel()

        versionRejected.emit(Unit)

        assertNull(viewModel.requiredUpdate.value)
    }
}
