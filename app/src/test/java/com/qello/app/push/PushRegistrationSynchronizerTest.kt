package com.qello.app.push

import com.qello.domain.model.UserAccount
import com.qello.domain.model.Withdrawal
import com.qello.domain.repository.PushDeviceRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.domain.result.AppError
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PushRegistrationSynchronizerTest {
    private val userAccountRepository = mockk<UserAccountRepository>()
    private val pushDeviceRepository = mockk<PushDeviceRepository> {
        every { syncFid() } returns flowOf(Unit)
    }

    private fun TestScope.createSynchronizer() = PushRegistrationSynchronizer(
        userAccountRepository = userAccountRepository,
        pushDeviceRepository = pushDeviceRepository,
        appScope = backgroundScope,
    )

    @Test
    fun `로그인 상태를 읽지 못해도 예외가 밖으로 나가지 않고 동기화하지 않는다`() = runTest {
        every { userAccountRepository.userAccount } returns flow { throw AppError.Local(IOException("disk")) }

        createSynchronizer().start()
        runCurrent()

        verify(exactly = 0) { pushDeviceRepository.syncFid() }
    }

    @Test
    fun `탈퇴를 철회하면 FID를 다시 동기화한다`() = runTest {
        val active = UserAccount(installationId = "installation", userId = "1", nickname = "켈로")
        val account = MutableStateFlow(active)
        every { userAccountRepository.userAccount } returns account
        createSynchronizer().start()
        runCurrent()

        account.value = active.copy(withdrawal = Withdrawal(null))
        runCurrent()
        verify(exactly = 1) { pushDeviceRepository.syncFid() }

        account.value = active
        runCurrent()
        verify(exactly = 2) { pushDeviceRepository.syncFid() }
    }

    @Test
    fun `로그인 상태가 되면 FID를 동기화한다`() = runTest {
        every { userAccountRepository.userAccount } returns flowOf(
            UserAccount(installationId = "installation", userId = "1", nickname = "켈로"),
        )

        createSynchronizer().start()
        runCurrent()

        verify(exactly = 1) { pushDeviceRepository.syncFid() }
    }
}
