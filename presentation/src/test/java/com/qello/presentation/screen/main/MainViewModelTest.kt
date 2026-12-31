package com.qello.presentation.screen.main

import com.qello.domain.model.UserAccount
import com.qello.domain.model.Withdrawal
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.UserAccountRepository
import com.qello.presentation.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val active = UserAccount(installationId = "installation", userId = "1", nickname = "켈로")
    private val account = MutableStateFlow(active)
    private val directionRepository = mockk<DirectionRepository>(relaxed = true)
    private val userAccountRepository = mockk<UserAccountRepository> {
        every { userAccount } returns account
    }
    private val viewModel by lazy { MainViewModel(directionRepository, userAccountRepository) }

    private fun verifyPresenceSent(times: Int) =
        coVerify(exactly = times) { directionRepository.updatePresence(any(), any(), any(), any()) }

    @Test
    fun `위치는 한 번만 보낸다`() = runTest {
        repeat(3) { viewModel.onLocationObtained(37.5, 127.0, 10.0) }

        verifyPresenceSent(times = 1)
    }

    @Test
    fun `탈퇴를 철회하면 서버가 지운 위치를 다시 보낸다`() = runTest {
        viewModel.onLocationObtained(37.5, 127.0, 10.0)
        account.value = active.copy(withdrawal = Withdrawal(null))
        account.value = active

        repeat(2) { viewModel.onLocationObtained(37.5, 127.0, 10.0) }

        verifyPresenceSent(times = 2)
    }
}
